package com.abhishek.railease.search.dto;

import com.abhishek.railease.train.ClassType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** One train the traveler can take from A to B on the chosen date. */
public record SearchResult(
        Long tripId,
        String trainNumber,
        String trainName,
        Stop from,
        Stop to,
        int durationMinutes,
        int distanceKm,
        List<ClassAvailability> classes
) {
    /** date + time at this stop (dates differ from the trip date on overnight trains). */
    public record Stop(String code, String name, String city, LocalDate date, LocalTime time, int sequence) {
    }

    /** availableSeats = totalSeats until bookings exist (M3). fare is null if not priced. */
    public record ClassAvailability(ClassType classType, int totalSeats, int availableSeats, BigDecimal fare) {
    }
}
