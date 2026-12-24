package com.abhishek.railease.search;

import com.abhishek.railease.common.BadRequestException;
import com.abhishek.railease.common.NotFoundException;
import com.abhishek.railease.search.dto.SearchResult;
import com.abhishek.railease.search.dto.SeatMapResponse;
import com.abhishek.railease.station.StationService;
import com.abhishek.railease.train.ClassType;
import com.abhishek.railease.train.Coach;
import com.abhishek.railease.train.Fare;
import com.abhishek.railease.train.FareRepository;
import com.abhishek.railease.train.RouteStation;
import com.abhishek.railease.train.RouteStationRepository;
import com.abhishek.railease.train.Train;
import com.abhishek.railease.trip.Trip;
import com.abhishek.railease.trip.TripRepository;
import com.abhishek.railease.trip.TripStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Traveler-facing reads: search and seat map.
 *
 * Design note: this is the READ side (a hint of CQRS). It queries route, trip and
 * fare data owned by other modules directly, read-only, because search needs joins
 * across all of them and must be fast. Writes still go only through each module's
 * own service. This basic version is the starting point for M2, which adds
 * pagination, indexes checked with EXPLAIN ANALYZE, and caching.
 */
@Service
public class SearchService {

    private final RouteStationRepository routeStationRepository;
    private final TripRepository tripRepository;
    private final FareRepository fareRepository;

    public SearchService(RouteStationRepository routeStationRepository, TripRepository tripRepository,
                         FareRepository fareRepository) {
        this.routeStationRepository = routeStationRepository;
        this.tripRepository = tripRepository;
        this.fareRepository = fareRepository;
    }

    /**
     * Trains from 'from' to 'to' that DEPART 'from' on 'date'.
     * For a station reached after midnight, the trip itself started the day before,
     * so we look up the trip on (date - day offset of the boarding stop).
     */
    @Transactional(readOnly = true)
    public List<SearchResult> search(String from, String to, LocalDate date) {
        String fromCode = StationService.normalize(from);
        String toCode = StationService.normalize(to);
        if (fromCode.equals(toCode)) {
            throw new BadRequestException("SAME_STATION", "From and To must be different stations");
        }

        List<SearchResult> results = new ArrayList<>();
        for (RouteStation[] pair : routeStationRepository.findConnections(fromCode, toCode)) {
            RouteStation fromStop = pair[0];
            RouteStation toStop = pair[1];
            Train train = fromStop.getTrain();
            RouteTimes times = new RouteTimes(train.getRoute());

            LocalDate tripDate = date.minusDays(times.departureDay(fromStop.getSequence()));
            Optional<Trip> trip = tripRepository.findByTrainIdAndTravelDateAndStatus(
                    train.getId(), tripDate, TripStatus.SCHEDULED);
            if (trip.isEmpty()) continue;

            results.add(new SearchResult(
                    trip.get().getId(), train.getNumber(), train.getName(),
                    new SearchResult.Stop(fromStop.getStation().getCode(), fromStop.getStation().getName(),
                            fromStop.getStation().getCity(), date, fromStop.getDepartureTime(), fromStop.getSequence()),
                    new SearchResult.Stop(toStop.getStation().getCode(), toStop.getStation().getName(),
                            toStop.getStation().getCity(),
                            tripDate.plusDays(times.arrivalDay(toStop.getSequence())),
                            toStop.getArrivalTime(), toStop.getSequence()),
                    times.minutesBetween(fromStop, toStop),
                    toStop.getDistanceKm() - fromStop.getDistanceKm(),
                    classes(train, fromStop.getSequence(), toStop.getSequence())));
        }
        results.sort(Comparator.comparing((SearchResult r) -> r.from().time()));
        return results;
    }

    private List<SearchResult.ClassAvailability> classes(Train train, int fromSeq, int toSeq) {
        Map<ClassType, Integer> seats = new EnumMap<>(ClassType.class);
        for (Coach c : train.getCoaches()) {
            seats.merge(c.getClassType(), c.getSeats().size(), Integer::sum);
        }
        Map<ClassType, BigDecimal> fares = new EnumMap<>(ClassType.class);
        for (Fare f : fareRepository.findByTrainIdOrderByClassTypeAscFromSequenceAscToSequenceAsc(train.getId())) {
            if (f.getFromSequence() == fromSeq && f.getToSequence() == toSeq) {
                fares.put(f.getClassType(), f.getAmount());
            }
        }
        // EnumMap iterates in enum order: SLEEPER, AC3, AC2, AC1 — cheapest first.
        return seats.entrySet().stream()
                .map(e -> new SearchResult.ClassAvailability(e.getKey(), e.getValue(), e.getValue(), fares.get(e.getKey())))
                .toList();
    }

    @Transactional(readOnly = true)
    public SeatMapResponse seatMap(Long tripId, ClassType classType) {
        Trip trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new NotFoundException("TRIP_NOT_FOUND", "Trip " + tripId + " not found"));
        Train train = trip.getTrain();
        List<SeatMapResponse.CoachMap> coaches = train.getCoaches().stream()
                .filter(c -> classType == null || c.getClassType() == classType)
                .map(c -> new SeatMapResponse.CoachMap(c.getCode(), c.getClassType(),
                        c.getSeats().stream()
                                .map(s -> new SeatMapResponse.SeatState(s.getId(), s.getSeatNumber(), s.getBerthType(), "AVAILABLE"))
                                .toList()))
                .toList();
        return new SeatMapResponse(trip.getId(), train.getNumber(), train.getName(), trip.getTravelDate(), coaches);
    }
}
