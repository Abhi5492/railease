package com.abhishek.railease.train.dto;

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
        List<CoachResponse> coaches
) {
    public record CoachResponse(
            Long id,
            String code,
            String classType,
            List<SeatResponse> seats
    ) {
    }

    public record SeatResponse(
            Long id,
            String seatNumber,
            String berthType
    ) {
    }
}
