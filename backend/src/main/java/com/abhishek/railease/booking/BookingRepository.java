package com.abhishek.railease.booking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    Optional<Booking> findByPnr(String pnr);

    boolean existsByPnr(String pnr);

    List<Booking> findByContactEmailIgnoreCaseOrderByCreatedAtDesc(String email);

    /**
     * Seat ids already taken on a trip, out of the ones asked for.
     * THE NAIVE CHECK: two requests can both run this, both see "free", and both insert.
     */
    @Query("""
            SELECT bs.seat.id FROM BookingSeat bs
            WHERE bs.booking.trip.id = :tripId
              AND bs.booking.status = com.abhishek.railease.booking.BookingStatus.CONFIRMED
              AND bs.seat.id IN :seatIds
            """)
    List<Long> findTakenSeatIds(@Param("tripId") Long tripId, @Param("seatIds") Collection<Long> seatIds);

    /** Every taken seat on a trip — for the seat map. */
    @Query("""
            SELECT bs.seat.id FROM BookingSeat bs
            WHERE bs.booking.trip.id = :tripId
              AND bs.booking.status = com.abhishek.railease.booking.BookingStatus.CONFIRMED
            """)
    List<Long> findTakenSeatIds(@Param("tripId") Long tripId);

    /** Booked seats per trip and class, for search availability. One query for many trips. */
    @Query("""
            SELECT new com.abhishek.railease.booking.BookedCount(b.trip.id, c.classType, COUNT(bs.id))
            FROM BookingSeat bs JOIN bs.booking b JOIN bs.seat s JOIN s.coach c
            WHERE b.trip.id IN :tripIds
              AND b.status = com.abhishek.railease.booking.BookingStatus.CONFIRMED
            GROUP BY b.trip.id, c.classType
            """)
    List<BookedCount> countBooked(@Param("tripIds") Collection<Long> tripIds);

    /** Counts rows per (trip, seat) that appear more than once: the double bookings. */
    @Query("""
            SELECT COUNT(bs.id) - COUNT(DISTINCT bs.seat.id) FROM BookingSeat bs
            WHERE bs.booking.trip.id = :tripId
              AND bs.booking.status = com.abhishek.railease.booking.BookingStatus.CONFIRMED
            """)
    long countDuplicateSeats(@Param("tripId") Long tripId);
}
