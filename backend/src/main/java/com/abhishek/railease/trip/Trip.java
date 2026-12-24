package com.abhishek.railease.trip;

import com.abhishek.railease.train.Train;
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

import java.time.LocalDate;

/**
 * One run of a train on one date. Train is the TEMPLATE ("12951 runs NDLS→BCT"),
 * Trip is the INSTANCE ("12951 on 1 Aug"). Bookings will reference trips.
 */
@Entity
@Table(name = "trip")
public class Trip {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "train_id")
    private Train train;

    @Column(name = "travel_date", nullable = false)
    private LocalDate travelDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TripStatus status;

    protected Trip() {
    }

    public Trip(Train train, LocalDate travelDate) {
        this.train = train;
        this.travelDate = travelDate;
        this.status = TripStatus.SCHEDULED;
    }

    public Long getId() {
        return id;
    }

    public Train getTrain() {
        return train;
    }

    public LocalDate getTravelDate() {
        return travelDate;
    }

    public TripStatus getStatus() {
        return status;
    }
}
