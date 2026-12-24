package com.abhishek.railease.trip.dto;

import com.abhishek.railease.trip.Trip;
import com.abhishek.railease.trip.TripStatus;

import java.time.LocalDate;

public record TripResponse(Long id, LocalDate travelDate, TripStatus status) {

    public static TripResponse from(Trip t) {
        return new TripResponse(t.getId(), t.getTravelDate(), t.getStatus());
    }
}
