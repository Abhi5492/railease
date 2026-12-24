package com.abhishek.railease.booking;

import com.abhishek.railease.booking.dto.BookingResponse;
import com.abhishek.railease.booking.dto.CreateBookingRequest;
import com.abhishek.railease.common.BadRequestException;
import com.abhishek.railease.common.ConflictException;
import com.abhishek.railease.common.NotFoundException;
import com.abhishek.railease.train.FareService;
import com.abhishek.railease.train.RouteStation;
import com.abhishek.railease.train.RouteTimes;
import com.abhishek.railease.train.Seat;
import com.abhishek.railease.train.Train;
import com.abhishek.railease.train.TrainService;
import com.abhishek.railease.trip.Trip;
import com.abhishek.railease.trip.TripService;
import com.abhishek.railease.trip.TripStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Creates and manages bookings.
 *
 * ⚠ M3 IS INTENTIONALLY NAIVE. create() does CHECK-THEN-ACT:
 *     1. SELECT: are any of these seats already booked?   → no
 *     2. ...load seats, look up fares...
 *     3. INSERT the booking
 * Two requests for the same seat can both pass step 1 before either reaches step 3.
 * Both insert → the seat is sold twice. Nothing in the database stops it yet.
 * BookingConcurrencyTest proves it; M4 fixes it three different ways.
 */
@Service
public class BookingService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final BookingRepository bookingRepository;
    private final TripService tripService;
    private final TrainService trainService;
    private final FareService fareService;

    public BookingService(BookingRepository bookingRepository, TripService tripService,
                          TrainService trainService, FareService fareService) {
        this.bookingRepository = bookingRepository;
        this.tripService = tripService;
        this.trainService = trainService;
        this.fareService = fareService;
    }

    @Transactional
    public BookingResponse create(CreateBookingRequest request) {
        Trip trip = tripService.getTripEntity(request.tripId());
        if (trip.getStatus() != TripStatus.SCHEDULED) {
            throw new BadRequestException("TRIP_NOT_BOOKABLE", "This trip is " + trip.getStatus());
        }
        Train train = trip.getTrain();
        int stops = train.getRoute().size();
        if (request.fromSequence() >= request.toSequence() || request.toSequence() > stops) {
            throw new BadRequestException("INVALID_JOURNEY", "Invalid boarding/destination stops for this train");
        }

        List<Long> seatIds = request.passengers().stream().map(CreateBookingRequest.PassengerDto::seatId).toList();
        Set<Long> distinct = new HashSet<>(seatIds);
        if (distinct.size() != seatIds.size()) {
            throw new BadRequestException("DUPLICATE_SEAT", "Each passenger needs a different seat");
        }

        // ---- STEP 1: CHECK. The race window opens here. ----
        List<Long> taken = bookingRepository.findTakenSeatIds(trip.getId(), distinct);
        if (!taken.isEmpty()) {
            throw new ConflictException("SEAT_UNAVAILABLE", "Seat(s) already booked: " + taken);
        }

        // ---- STEP 2: the "slow" work between check and insert. ----
        Map<Long, Seat> seats = trainService.getSeats(distinct).stream()
                .collect(Collectors.toMap(Seat::getId, Function.identity()));
        for (Long id : distinct) {
            Seat seat = seats.get(id);
            if (seat == null || !seat.getCoach().getTrain().getId().equals(train.getId())) {
                throw new BadRequestException("SEAT_NOT_ON_TRAIN", "Seat " + id + " is not on this train");
            }
        }

        Booking booking = new Booking(newPnr(), trip, request.fromSequence(), request.toSequence(),
                request.contactEmail().trim().toLowerCase(Locale.ROOT));
        for (CreateBookingRequest.PassengerDto p : request.passengers()) {
            Seat seat = seats.get(p.seatId());
            BigDecimal fare = fareService
                    .findFare(train.getId(), seat.getCoach().getClassType(), request.fromSequence(), request.toSequence())
                    .orElseThrow(() -> new BadRequestException("FARE_NOT_FOUND",
                            "No " + seat.getCoach().getClassType() + " fare for this journey"));
            booking.addSeat(new BookingSeat(seat, p.name().trim(), p.age(), p.gender(), fare));
        }

        // ---- STEP 3: ACT. If another request passed step 1 meanwhile, we both insert. ----
        bookingRepository.save(booking);
        return toResponse(booking);
    }

    @Transactional(readOnly = true)
    public BookingResponse get(String pnr) {
        return toResponse(find(pnr));
    }

    /** "My trips" until login exists (M5): bookings for a contact email, newest first. */
    @Transactional(readOnly = true)
    public List<BookingResponse> listByEmail(String email) {
        return bookingRepository.findByContactEmailIgnoreCaseOrderByCreatedAtDesc(email.trim()).stream()
                .map(this::toResponse)
                .toList();
    }

    /**
     * Cancel frees the seats (availability only counts CONFIRMED bookings).
     * Until login exists, the caller must know the contact email. A wrong email gets
     * the same 404 as a wrong PNR, so the API doesn't reveal which PNRs exist.
     */
    @Transactional
    public BookingResponse cancel(String pnr, String email) {
        Booking booking = find(pnr);
        if (!booking.getContactEmail().equalsIgnoreCase(email.trim())) {
            throw notFound(pnr);
        }
        booking.cancel();
        return toResponse(booking);
    }

    private Booking find(String pnr) {
        return bookingRepository.findByPnr(pnr).orElseThrow(() -> notFound(pnr));
    }

    private static NotFoundException notFound(String pnr) {
        return new NotFoundException("BOOKING_NOT_FOUND", "No booking with PNR " + pnr);
    }

    /** 10 random digits, first one non-zero. Retries on the (rare) collision. */
    private String newPnr() {
        String pnr;
        do {
            pnr = (1 + RANDOM.nextInt(9)) + String.format("%09d", RANDOM.nextInt(1_000_000_000));
        } while (bookingRepository.existsByPnr(pnr));
        return pnr;
    }

    private BookingResponse toResponse(Booking b) {
        Trip trip = b.getTrip();
        Train train = trip.getTrain();
        List<RouteStation> route = train.getRoute();
        RouteTimes times = new RouteTimes(route);
        RouteStation from = route.get(b.getFromSequence() - 1);
        RouteStation to = route.get(b.getToSequence() - 1);

        List<BookingResponse.Passenger> passengers = b.getSeats().stream()
                .map(s -> new BookingResponse.Passenger(s.getPassengerName(), s.getPassengerAge(), s.getPassengerGender(),
                        s.getSeat().getCoach().getCode(), s.getSeat().getSeatNumber(), s.getSeat().getBerthType(),
                        s.getSeat().getCoach().getClassType(), s.getFare()))
                .toList();

        return new BookingResponse(
                b.getPnr(), b.getStatus(), train.getNumber(), train.getName(),
                new BookingResponse.Stop(from.getStation().getCode(), from.getStation().getName(), from.getStation().getCity(),
                        trip.getTravelDate().plusDays(times.departureDay(from.getSequence())), from.getDepartureTime()),
                new BookingResponse.Stop(to.getStation().getCode(), to.getStation().getName(), to.getStation().getCity(),
                        trip.getTravelDate().plusDays(times.arrivalDay(to.getSequence())), to.getArrivalTime()),
                times.minutesBetween(from, to),
                b.getContactEmail(), b.getTotalAmount(), b.getCreatedAt(), passengers);
    }
}
