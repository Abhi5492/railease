package com.abhishek.railease.train;

import com.abhishek.railease.station.Station;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalTime;

/**
 * One stop on a train's route. Train <-> Station is many-to-many, but the link has
 * its own data (order + timings), so it's a real entity instead of a hidden
 * @ManyToMany join table. Rule of thumb: if the link has attributes, model it.
 */
@Entity
@Table(name = "route_station")
public class RouteStation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "train_id")
    private Train train;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "station_id")
    private Station station;

    @Column(nullable = false)
    private int sequence;

    @Column(name = "distance_km", nullable = false)
    private int distanceKm;

    @Column(name = "arrival_time")
    private LocalTime arrivalTime;

    @Column(name = "departure_time")
    private LocalTime departureTime;

    protected RouteStation() {
    }

    public RouteStation(Station station, int sequence, int distanceKm, LocalTime arrivalTime, LocalTime departureTime) {
        this.station = station;
        this.sequence = sequence;
        this.distanceKm = distanceKm;
        this.arrivalTime = arrivalTime;
        this.departureTime = departureTime;
    }

    void setTrain(Train train) {
        this.train = train;
    }

    public Long getId() {
        return id;
    }

    public Train getTrain() {
        return train;
    }

    public Station getStation() {
        return station;
    }

    public int getSequence() {
        return sequence;
    }

    public int getDistanceKm() {
        return distanceKm;
    }

    public LocalTime getArrivalTime() {
        return arrivalTime;
    }

    public LocalTime getDepartureTime() {
        return departureTime;
    }
}
