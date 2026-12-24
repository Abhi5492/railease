package com.abhishek.railease.train.dto;

import com.abhishek.railease.train.BerthType;
import com.abhishek.railease.train.ClassType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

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
 *
 * VALIDATION: the annotations below are checked when the controller parameter is
 * marked @Valid. @Valid on a List field makes validation CASCADE into each element —
 * without it, coaches and seats would never be checked. Sizes match the DB columns
 * in V1, so bad input is rejected with a 400 before it can hit a DB error (500).
 */
public record CreateTrainRequest(
        @NotBlank @Size(max = 10) String number,
        @NotBlank @Size(max = 100) String name,
        @NotEmpty List<@Valid CoachDto> coaches
) {
    public record CoachDto(
            @NotBlank @Size(max = 10) String code,
            @NotNull ClassType classType,
            @NotEmpty List<@Valid SeatDto> seats
    ) {
    }

    public record SeatDto(
            @NotBlank @Size(max = 10) String seatNumber,
            @NotNull BerthType berthType
    ) {
    }
}
