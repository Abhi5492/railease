package com.abhishek.railease.trip;

import com.abhishek.railease.common.BadRequestException;
import com.abhishek.railease.common.NotFoundException;
import com.abhishek.railease.train.Train;
import com.abhishek.railease.train.TrainService;
import com.abhishek.railease.trip.dto.ScheduleTripsRequest;
import com.abhishek.railease.trip.dto.ScheduleTripsResponse;
import com.abhishek.railease.trip.dto.TripResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class TripService {

    /** Don't let one request create years of trips by accident. */
    static final int MAX_DAYS_PER_REQUEST = 120;

    private final TripRepository tripRepository;
    private final TrainService trainService;
    private final Clock clock;

    // Clock is injected (see ClockConfig) so tests can pretend "today" is any date.
    public TripService(TripRepository tripRepository, TrainService trainService, Clock clock) {
        this.tripRepository = tripRepository;
        this.trainService = trainService;
        this.clock = clock;
    }

    /**
     * Create a trip for every day in [fromDate, toDate] that doesn't have one yet.
     *
     * IDEMPOTENT on purpose: calling it twice with the same range creates nothing the
     * second time (the response says skipped = N). Safe to retry after a timeout.
     * If two calls race, UNIQUE(train_id, travel_date) rejects the loser → 409.
     */
    @Transactional
    public ScheduleTripsResponse schedule(Long trainId, ScheduleTripsRequest request) {
        LocalDate from = request.fromDate();
        LocalDate to = request.toDate();
        if (from.isAfter(to)) {
            throw new BadRequestException("INVALID_DATES", "fromDate must be on or before toDate");
        }
        if (from.isBefore(LocalDate.now(clock))) {
            throw new BadRequestException("INVALID_DATES", "Can't schedule trips in the past");
        }
        long days = ChronoUnit.DAYS.between(from, to) + 1;
        if (days > MAX_DAYS_PER_REQUEST) {
            throw new BadRequestException("INVALID_DATES",
                    "At most " + MAX_DAYS_PER_REQUEST + " days per request (asked for " + days + ")");
        }

        Train train = trainService.getTrainEntity(trainId);
        if (train.getRoute().size() < 2) {
            throw new BadRequestException("ROUTE_REQUIRED", "Set the train's route before scheduling trips");
        }

        Set<LocalDate> existing = new HashSet<>(tripRepository.findScheduledDates(trainId, from, to));
        List<Trip> toCreate = from.datesUntil(to.plusDays(1))
                .filter(d -> !existing.contains(d))
                .map(d -> new Trip(train, d))
                .toList();
        tripRepository.saveAll(toCreate);
        return new ScheduleTripsResponse(toCreate.size(), existing.size());
    }

    /** For other modules (bookings): load the trip or fail with 404. */
    @Transactional(readOnly = true)
    public Trip getTripEntity(Long id) {
        return tripRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("TRIP_NOT_FOUND", "Trip " + id + " not found"));
    }

    @Transactional(readOnly = true)
    public long countUpcoming() {
        return tripRepository.countByTravelDateGreaterThanEqual(LocalDate.now(clock));
    }

    @Transactional(readOnly = true)
    public List<TripResponse> list(Long trainId, LocalDate from, LocalDate to) {
        trainService.getTrainEntity(trainId); // 404 if the train doesn't exist
        LocalDate start = from != null ? from : LocalDate.now(clock);
        LocalDate end = to != null ? to : start.plusDays(30);
        return tripRepository.findByTrainIdAndTravelDateBetweenOrderByTravelDate(trainId, start, end).stream()
                .map(TripResponse::from)
                .toList();
    }
}
