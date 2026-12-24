package com.abhishek.railease.booking;

import com.abhishek.railease.train.Seat;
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
import jakarta.persistence.Table;

import java.math.BigDecimal;

/** One seat in a booking, with its passenger and the fare charged for it. */
@Entity
@Table(name = "booking_seat")
public class BookingSeat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id")
    private Booking booking;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "seat_id")
    private Seat seat;

    @Column(name = "passenger_name", nullable = false, length = 100)
    private String passengerName;

    @Column(name = "passenger_age", nullable = false)
    private int passengerAge;

    @Enumerated(EnumType.STRING)
    @Column(name = "passenger_gender", nullable = false, length = 10)
    private Gender passengerGender;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal fare;

    protected BookingSeat() {
    }

    public BookingSeat(Seat seat, String passengerName, int passengerAge, Gender passengerGender, BigDecimal fare) {
        this.seat = seat;
        this.passengerName = passengerName;
        this.passengerAge = passengerAge;
        this.passengerGender = passengerGender;
        this.fare = fare;
    }

    void setBooking(Booking booking) {
        this.booking = booking;
    }

    public Long getId() { return id; }
    public Seat getSeat() { return seat; }
    public String getPassengerName() { return passengerName; }
    public int getPassengerAge() { return passengerAge; }
    public Gender getPassengerGender() { return passengerGender; }
    public BigDecimal getFare() { return fare; }
}
