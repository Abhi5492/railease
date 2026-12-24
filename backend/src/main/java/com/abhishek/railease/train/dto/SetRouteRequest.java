package com.abhishek.railease.train.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalTime;
import java.util.List;

/**
 * Body of PUT /api/admin/trains/{id}/route. Stops are given IN ORDER; the server
 * assigns sequence 1, 2, 3... from that order (the client can't get it wrong).
 * Times are "HH:mm" strings, e.g. "16:55".
 */
public record SetRouteRequest(
        @NotNull @Size(min = 2, message = "a route needs at least 2 stops") List<@Valid StopDto> stops
) {
    public record StopDto(
            @NotBlank String stationCode,
            @NotNull @Min(0) Integer distanceKm,
            LocalTime arrivalTime,
            LocalTime departureTime
    ) {
    }
}
