package com.abhishek.railease.train.dto;

import com.abhishek.railease.train.BerthType;
import com.abhishek.railease.train.ClassType;

import java.time.LocalTime;
import java.util.List;

/**
 * The OUTPUT shape returned to the client (includes DB-generated ids).
 * Again a DTO, so we never serialize JPA entities directly — that avoids
 * lazy-loading surprises and infinite loops from bidirectional relationships.
 */
public record TrainResponse(
        Long id,
        String number,
        String name,
        List<StopResponse> route,
        List<CoachResponse> coaches
) {
    public record StopResponse(
            int sequence,
            String stationCode,
            String stationName,
            String city,
            int distanceKm,
            LocalTime arrivalTime,
            LocalTime departureTime
    ) {
    }

    public record CoachResponse(
            Long id,
            String code,
            ClassType classType,
            List<SeatResponse> seats
    ) {
    }

    public record SeatResponse(
            Long id,
            String seatNumber,
            BerthType berthType
    ) {
    }
}
