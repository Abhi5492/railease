package com.abhishek.railease.train.dto;

import com.abhishek.railease.train.ClassType;

import java.math.BigDecimal;

public record FareResponse(
        Long id,
        ClassType classType,
        int fromSequence,
        int toSequence,
        String fromStation,
        String toStation,
        BigDecimal amount
) {
}
