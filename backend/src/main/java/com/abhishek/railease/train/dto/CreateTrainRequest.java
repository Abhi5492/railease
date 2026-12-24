package com.abhishek.railease.train.dto;

import java.util.List;

/**
 * The INPUT shape for "create a train". This is a DTO (Data Transfer Object) —
 * the JSON body the admin sends. We use Java 'record's: immutable, concise data
 * carriers (the compiler generates the constructor, getters, equals, etc.).
 *
 * WHY a DTO instead of accepting the Train entity directly?
 *   - Decoupling: the API shape can differ from the DB shape and evolve separately.
 *   - Safety: clients can't set fields like 'id' or tamper with internal state.
 *   - Clarity: this file documents exactly what the endpoint expects.
 *
 * Jackson maps the incoming JSON to these records automatically.
 */
public record CreateTrainRequest(
        String number,
        String name,
        List<CoachDto> coaches
) {
    public record CoachDto(
            String code,
            String classType,
            List<SeatDto> seats
    ) {
    }

    public record SeatDto(
            String seatNumber,
            String berthType
    ) {
    }
}
