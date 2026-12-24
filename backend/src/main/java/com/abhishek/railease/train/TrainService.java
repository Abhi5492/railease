package com.abhishek.railease.train;

import com.abhishek.railease.common.BadRequestException;
import com.abhishek.railease.common.ConflictException;
import com.abhishek.railease.common.NotFoundException;
import com.abhishek.railease.common.PageResponse;
import com.abhishek.railease.station.Station;
import com.abhishek.railease.station.StationService;
import com.abhishek.railease.train.dto.CreateTrainRequest;
import com.abhishek.railease.train.dto.SetRouteRequest;
import com.abhishek.railease.train.dto.TrainResponse;
import com.abhishek.railease.train.dto.TrainSummaryResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The SERVICE layer holds business logic and sits between the Controller
 * (HTTP concerns) and the Repository (DB concerns). Controllers stay thin;
 * rules live here.
 */
@Service
public class TrainService {

    private final TrainRepository trainRepository;
    private final CoachRepository coachRepository;
    private final SeatRepository seatRepository;
    private final StationService stationService;

    // Constructor injection: Spring passes in the beans automatically.
    public TrainService(TrainRepository trainRepository, CoachRepository coachRepository, SeatRepository seatRepository,
                        StationService stationService) {
        this.trainRepository = trainRepository;
        this.coachRepository = coachRepository;
        this.seatRepository = seatRepository;
        this.stationService = stationService;
    }

    /**
     * Create a train with its coaches and seats.
     *
     * @Transactional → everything in this method runs in ONE database transaction.
     * If any insert fails partway, the whole thing rolls back — you never end up
     * with a train that has half its coaches.
     */
    @Transactional
    public TrainResponse createTrain(CreateTrainRequest request) {
        if (trainRepository.existsByNumber(request.number())) {
            // 409 Conflict: the input is fine, it just clashes with existing data.
            throw new ConflictException("TRAIN_EXISTS", "Train " + request.number() + " already exists");
        }

        // Coach codes must be unique within the train (also a DB constraint; we check
        // first to give a clear message instead of a generic constraint error).
        Set<String> codes = new HashSet<>();
        for (CreateTrainRequest.CoachDto c : request.coaches()) {
            if (!codes.add(c.code())) {
                throw new BadRequestException("DUPLICATE_COACH", "Coach " + c.code() + " appears twice");
            }
            Set<String> seatNumbers = new HashSet<>();
            for (CreateTrainRequest.SeatDto s : c.seats()) {
                if (!seatNumbers.add(s.seatNumber())) {
                    throw new BadRequestException("DUPLICATE_SEAT",
                            "Seat " + s.seatNumber() + " appears twice in coach " + c.code());
                }
            }
        }

        // Build the in-memory object graph from the DTO...
        Train train = new Train(request.number(), request.name());
        for (CreateTrainRequest.CoachDto coachDto : request.coaches()) {
            Coach coach = new Coach(coachDto.code(), coachDto.classType());
            for (CreateTrainRequest.SeatDto seatDto : coachDto.seats()) {
                coach.addSeat(new Seat(seatDto.seatNumber(), seatDto.berthType()));
            }
            train.addCoach(coach);
        }

        // ...then save. Because of cascade = ALL on the relationships, this single
        // save() persists the train, all coaches, and all seats.
        Train saved = trainRepository.save(train);

        return toResponse(saved);
    }

    /**
     * readOnly = true is a hint that this transaction won't write — lets the DB/driver
     * optimize. It ALSO keeps the transaction open while we read the lazy collections
     * during mapping (otherwise you'd hit a LazyInitializationException).
     */
    @Transactional(readOnly = true)
    public TrainResponse getTrain(Long id) {
        Train train = trainRepository.findWithCoachesById(id)
                .orElseThrow(() -> trainNotFound(id));
        return toResponse(train);
    }

    /**
     * One page of trains as light summaries, optionally filtered by number or name.
     *
     * Query budget, independent of page size: page (1) + total count (1) +
     * seat/coach counts via GROUP BY (1) + routes (1, batched) + their stations (1, batched).
     * The first version loaded every Seat entity of every train just to count them
     * (~89k rows for 203 trains, ~400 ms); counting in SQL returns one row per train/class.
     */
    @Transactional(readOnly = true)
    public PageResponse<TrainSummaryResponse> listTrains(String query, Pageable pageable) {
        String q = query == null ? "" : query.trim();
        Page<Train> page = trainRepository.findByNumberContainingIgnoreCaseOrNameContainingIgnoreCase(q, q, pageable);

        Map<Long, long[]> counts = new HashMap<>(); // trainId -> {coaches, seats}
        if (page.hasContent()) {
            List<Long> ids = page.getContent().stream().map(Train::getId).toList();
            for (SeatCount sc : coachRepository.countSeats(ids)) {
                long[] c = counts.computeIfAbsent(sc.trainId(), k -> new long[2]);
                c[0] += sc.coaches();
                c[1] += sc.seats();
            }
        }

        List<TrainSummaryResponse> items = page.getContent().stream()
                .map(t -> {
                    List<RouteStation> route = t.getRoute();
                    long[] c = counts.getOrDefault(t.getId(), new long[2]);
                    return new TrainSummaryResponse(
                            t.getId(), t.getNumber(), t.getName(), (int) c[0], (int) c[1],
                            route.isEmpty() ? null : route.getFirst().getStation().getCode(),
                            route.isEmpty() ? null : route.getLast().getStation().getCode(),
                            route.size());
                })
                .toList();
        return PageResponse.of(page, items);
    }

    /** Totals for the console header: one COUNT query each. */
    @Transactional(readOnly = true)
    public Map<String, Long> totals() {
        return Map.of("trains", trainRepository.count(), "coaches", coachRepository.count());
    }

    /**
     * Replace the train's whole route with the given ordered stops.
     *
     * Business rules (things @Valid annotations can't express):
     *   - no station twice
     *   - first stop at 0 km, distances strictly increasing
     *   - every stop except the last has a departure time; every stop except the first an arrival time
     */
    @Transactional
    public TrainResponse setRoute(Long trainId, SetRouteRequest request) {
        Train train = trainRepository.findById(trainId).orElseThrow(() -> trainNotFound(trainId));
        List<SetRouteRequest.StopDto> stops = request.stops();

        // LinkedHashSet keeps route order, so error messages list stations in that order.
        Set<String> seen = new LinkedHashSet<>();
        for (int i = 0; i < stops.size(); i++) {
            SetRouteRequest.StopDto stop = stops.get(i);
            String code = StationService.normalize(stop.stationCode());
            boolean first = i == 0;
            boolean last = i == stops.size() - 1;

            if (!seen.add(code)) {
                throw new BadRequestException("DUPLICATE_STATION", "Station " + code + " appears twice in the route");
            }
            if (first && stop.distanceKm() != 0) {
                throw new BadRequestException("INVALID_ROUTE", "The first stop must be at distance 0 km");
            }
            if (!first && stop.distanceKm() <= stops.get(i - 1).distanceKm()) {
                throw new BadRequestException("INVALID_ROUTE",
                        "Distance must increase at every stop (stop " + (i + 1) + ", " + code + ")");
            }
            if (!last && stop.departureTime() == null) {
                throw new BadRequestException("INVALID_ROUTE", "Stop " + (i + 1) + " (" + code + ") needs a departure time");
            }
            if (!first && stop.arrivalTime() == null) {
                throw new BadRequestException("INVALID_ROUTE", "Stop " + (i + 1) + " (" + code + ") needs an arrival time");
            }
        }

        // One query for all stations; 404 lists every unknown code.
        Map<String, Station> stations = stationService.getByCodes(seen);

        // Replace the old route. flush() matters: Hibernate normally runs INSERTs
        // BEFORE DELETEs at commit, which would violate UNIQUE(train_id, sequence)
        // (new stop #1 inserted while old stop #1 still exists). Flushing the
        // deletes first avoids that.
        train.getRoute().clear();
        trainRepository.flush();

        for (int i = 0; i < stops.size(); i++) {
            SetRouteRequest.StopDto stop = stops.get(i);
            train.addStop(
                    stations.get(StationService.normalize(stop.stationCode())),
                    stop.distanceKm(),
                    i == 0 ? null : stop.arrivalTime(),
                    i == stops.size() - 1 ? null : stop.departureTime());
        }
        trainRepository.flush();
        return toResponse(train);
    }

    /**
     * For other modules (trips, fares): load the entity or fail with 404.
     * Lets them reference a Train without touching TrainRepository directly.
     */
    @Transactional(readOnly = true)
    public Train getTrainEntity(Long id) {
        return trainRepository.findById(id).orElseThrow(() -> trainNotFound(id));
    }

    /** For other modules (bookings): seats by id, with their coach loaded in the same query. */
    @Transactional(readOnly = true)
    public List<Seat> getSeats(Collection<Long> seatIds) {
        return seatRepository.findWithCoachByIdIn(seatIds);
    }

    private static NotFoundException trainNotFound(Long id) {
        return new NotFoundException("TRAIN_NOT_FOUND", "Train " + id + " not found");
    }

    // ----- entity -> DTO mapping -----

    private TrainResponse toResponse(Train train) {
        List<TrainResponse.StopResponse> route = train.getRoute().stream()
                .map(r -> new TrainResponse.StopResponse(
                        r.getSequence(), r.getStation().getCode(), r.getStation().getName(),
                        r.getStation().getCity(), r.getDistanceKm(), r.getArrivalTime(), r.getDepartureTime()))
                .toList();
        List<TrainResponse.CoachResponse> coaches = train.getCoaches().stream()
                .map(this::toCoachResponse)
                .toList();
        return new TrainResponse(train.getId(), train.getNumber(), train.getName(), route, coaches);
    }

    private TrainResponse.CoachResponse toCoachResponse(Coach coach) {
        List<TrainResponse.SeatResponse> seats = coach.getSeats().stream()
                .map(s -> new TrainResponse.SeatResponse(s.getId(), s.getSeatNumber(), s.getBerthType()))
                .toList();
        return new TrainResponse.CoachResponse(coach.getId(), coach.getCode(), coach.getClassType(), seats);
    }
}
