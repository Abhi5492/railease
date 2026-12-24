package com.abhishek.railease.search;

import com.abhishek.railease.booking.BookedCount;
import com.abhishek.railease.booking.BookingRepository;
import com.abhishek.railease.common.BadRequestException;
import com.abhishek.railease.common.NotFoundException;
import com.abhishek.railease.search.dto.SearchResult;
import com.abhishek.railease.search.dto.SeatMapResponse;
import com.abhishek.railease.station.StationService;
import com.abhishek.railease.train.ClassType;
import com.abhishek.railease.train.CoachRepository;
import com.abhishek.railease.train.Fare;
import com.abhishek.railease.train.FareRepository;
import com.abhishek.railease.train.RouteStation;
import com.abhishek.railease.train.RouteStationRepository;
import com.abhishek.railease.train.RouteTimes;
import com.abhishek.railease.train.SeatCount;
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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Traveler-facing reads: search and seat map.
 *
 * Design note: this is the READ side (a hint of CQRS). It queries route, trip and
 * fare data owned by other modules directly, read-only, because search needs joins
 * across all of them and must be fast. Writes still go only through each module's
 * own service.
 *
 * Query budget (M2): search runs a FIXED number of queries no matter how many trains
 * match — connections (1) + routes for day offsets (1, batched) + trips (1) +
 * fares (1) + seat counts (1) + booked counts (1). The first version ran ~2.5 queries per result.
 */
@Service
public class SearchService {

    private final RouteStationRepository routeStationRepository;
    private final TripRepository tripRepository;
    private final FareRepository fareRepository;
    private final CoachRepository coachRepository;
    private final BookingRepository bookingRepository;

    public SearchService(RouteStationRepository routeStationRepository, TripRepository tripRepository,
                         FareRepository fareRepository, CoachRepository coachRepository,
                         BookingRepository bookingRepository) {
        this.routeStationRepository = routeStationRepository;
        this.tripRepository = tripRepository;
        this.fareRepository = fareRepository;
        this.coachRepository = coachRepository;
        this.bookingRepository = bookingRepository;
    }

    /** A train that serves from → to, before we know if it runs on the date. */
    private record Candidate(RouteStation from, RouteStation to, RouteTimes times, LocalDate tripDate) {
        Train train() {
            return from.getTrain();
        }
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

        // 1 query: every (from, to) stop pair, with stations and train fetched.
        List<Candidate> candidates = new ArrayList<>();
        for (Object[] row : routeStationRepository.findConnections(fromCode, toCode)) {
            RouteStation f = (RouteStation) row[0];
            RouteStation t = (RouteStation) row[1];
            // 1 batched query loads the routes of ALL these trains (default_batch_fetch_size).
            RouteTimes times = new RouteTimes(f.getTrain().getRoute());
            candidates.add(new Candidate(f, t, times, date.minusDays(times.departureDay(f.getSequence()))));
        }
        if (candidates.isEmpty()) return List.of();

        Set<Long> trainIds = new HashSet<>();
        Set<LocalDate> dates = new HashSet<>();
        Set<Integer> froms = new HashSet<>();
        Set<Integer> tos = new HashSet<>();
        for (Candidate c : candidates) {
            trainIds.add(c.train().getId());
            dates.add(c.tripDate());
            froms.add(c.from().getSequence());
            tos.add(c.to().getSequence());
        }

        // 1 query: trips for all trains/dates. Keyed "trainId|date" for lookup.
        Map<String, Trip> trips = new HashMap<>();
        for (Trip trip : tripRepository.findForSearch(trainIds, dates, TripStatus.SCHEDULED)) {
            trips.put(trip.getTrain().getId() + "|" + trip.getTravelDate(), trip);
        }

        // 1 query: fares for all trains. Keyed "trainId|from|to|class".
        Map<String, BigDecimal> fares = new HashMap<>();
        for (Fare f : fareRepository.findForSearch(trainIds, froms, tos)) {
            fares.put(f.getTrain().getId() + "|" + f.getFromSequence() + "|" + f.getToSequence() + "|" + f.getClassType(), f.getAmount());
        }

        // 1 query: seat totals per train and class, counted by the database.
        Map<Long, Map<ClassType, Integer>> seats = new HashMap<>();
        for (SeatCount sc : coachRepository.countSeats(trainIds)) {
            seats.computeIfAbsent(sc.trainId(), k -> new EnumMap<>(ClassType.class)).put(sc.classType(), (int) sc.seats());
        }

        // 1 query: confirmed seats per trip and class. Keyed "tripId|class".
        Map<String, Long> booked = new HashMap<>();
        if (!trips.isEmpty()) {
            List<Long> tripIds = trips.values().stream().map(Trip::getId).toList();
            for (BookedCount bc : bookingRepository.countBooked(tripIds)) {
                booked.put(bc.tripId() + "|" + bc.classType(), bc.booked());
            }
        }

        List<SearchResult> results = new ArrayList<>();
        for (Candidate c : candidates) {
            Trip trip = trips.get(c.train().getId() + "|" + c.tripDate());
            if (trip == null) continue; // the train doesn't run that day
            results.add(toResult(c, trip, date, fares, seats.getOrDefault(c.train().getId(), Map.of()), booked));
        }
        results.sort(Comparator.comparing((SearchResult r) -> r.from().time()));
        return results;
    }

    private SearchResult toResult(Candidate c, Trip trip, LocalDate date, Map<String, BigDecimal> fares,
                                  Map<ClassType, Integer> seatsByClass, Map<String, Long> booked) {
        RouteStation f = c.from();
        RouteStation t = c.to();
        Train train = c.train();
        // EnumMap iterates in enum order: SLEEPER, AC3, AC2, AC1 — cheapest first.
        List<SearchResult.ClassAvailability> classes = new EnumMap<>(seatsByClass).entrySet().stream()
                .map(e -> new SearchResult.ClassAvailability(e.getKey(), e.getValue(),
                        Math.max(0, e.getValue() - booked.getOrDefault(trip.getId() + "|" + e.getKey(), 0L).intValue()),
                        fares.get(train.getId() + "|" + f.getSequence() + "|" + t.getSequence() + "|" + e.getKey())))
                .toList();
        return new SearchResult(
                trip.getId(), train.getNumber(), train.getName(),
                new SearchResult.Stop(f.getStation().getCode(), f.getStation().getName(), f.getStation().getCity(),
                        date, f.getDepartureTime(), f.getSequence()),
                new SearchResult.Stop(t.getStation().getCode(), t.getStation().getName(), t.getStation().getCity(),
                        c.tripDate().plusDays(c.times().arrivalDay(t.getSequence())), t.getArrivalTime(), t.getSequence()),
                c.times().minutesBetween(f, t),
                t.getDistanceKm() - f.getDistanceKm(),
                classes);
    }

    @Transactional(readOnly = true)
    public SeatMapResponse seatMap(Long tripId, ClassType classType) {
        Trip trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new NotFoundException("TRIP_NOT_FOUND", "Trip " + tripId + " not found"));
        Train train = trip.getTrain();
        Set<Long> taken = new HashSet<>(bookingRepository.findTakenSeatIds(tripId));
        List<SeatMapResponse.CoachMap> coaches = train.getCoaches().stream()
                .filter(c -> classType == null || c.getClassType() == classType)
                .map(c -> new SeatMapResponse.CoachMap(c.getCode(), c.getClassType(),
                        c.getSeats().stream()
                                .map(s -> new SeatMapResponse.SeatState(s.getId(), s.getSeatNumber(), s.getBerthType(),
                                        taken.contains(s.getId()) ? "BOOKED" : "AVAILABLE"))
                                .toList()))
                .toList();
        return new SeatMapResponse(trip.getId(), train.getNumber(), train.getName(), trip.getTravelDate(), coaches);
    }
}
