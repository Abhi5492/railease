package com.abhishek.railease.trip.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/** Body of POST /api/admin/trains/{id}/trips — create one trip per day, both ends inclusive. */
public record ScheduleTripsRequest(
        @NotNull LocalDate fromDate,
        @NotNull LocalDate toDate
) {
}
