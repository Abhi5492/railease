package com.abhishek.railease.train.dto;

import com.abhishek.railease.train.ClassType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

/** Body of PUT /api/admin/trains/{id}/fares — replaces all fares of the train. */
public record SetFaresRequest(
        @NotEmpty List<@Valid FareDto> fares
) {
    public record FareDto(
            @NotNull ClassType classType,
            @NotNull @Min(1) Integer fromSequence,
            @NotNull @Min(2) Integer toSequence,
            @NotNull @DecimalMin(value = "0.01") @Digits(integer = 8, fraction = 2) BigDecimal amount
    ) {
    }
}
