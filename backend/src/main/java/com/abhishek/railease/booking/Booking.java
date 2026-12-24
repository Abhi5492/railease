package com.abhishek.railease.booking;

import com.abhishek.railease.common.ConflictException;
import com.abhishek.railease.trip.Trip;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * A booking is the HEADER (who, which trip, total, status); BookingSeat rows are the
 * LINES (one per seat + passenger). Same shape as Order / OrderItem.
 *
 * Status changes go through methods that check the current state (cancel()), so no
 * code can move a booking into an illegal state by setting a field.
 */
@Entity
@Table(name = "booking")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 10)
    private String pnr;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "trip_id")
    private Trip trip;

    @Column(name = "from_sequence", nullable = false)
    private int fromSequence;

    @Column(name = "to_sequence", nullable = false)
    private int toSequence;

    @Column(name = "contact_email", nullable = false)
    private String contactEmail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BookingStatus status;

    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<BookingSeat> seats = new ArrayList<>();

    protected Booking() {
    }

    public Booking(String pnr, Trip trip, int fromSequence, int toSequence, String contactEmail) {
        this.pnr = pnr;
        this.trip = trip;
        this.fromSequence = fromSequence;
        this.toSequence = toSequence;
        this.contactEmail = contactEmail;
        this.status = BookingStatus.CONFIRMED;   // M7 will start bookings as PENDING until paid
    }

    /** Adds a passenger in a seat and keeps the total in sync. */
    public void addSeat(BookingSeat seat) {
        seats.add(seat);
        seat.setBooking(this);
        totalAmount = totalAmount.add(seat.getFare());
    }

    /** Only a confirmed booking can be cancelled; cancelling twice is an error, not a no-op. */
    public void cancel() {
        if (status != BookingStatus.CONFIRMED) {
            throw new ConflictException("BOOKING_NOT_CANCELLABLE", "Booking " + pnr + " is " + status);
        }
        status = BookingStatus.CANCELLED;
    }

    public Long getId() { return id; }
    public String getPnr() { return pnr; }
    public Trip getTrip() { return trip; }
    public int getFromSequence() { return fromSequence; }
    public int getToSequence() { return toSequence; }
    public String getContactEmail() { return contactEmail; }
    public BookingStatus getStatus() { return status; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public Instant getCreatedAt() { return createdAt; }
    public List<BookingSeat> getSeats() { return seats; }
}
