package com.abhishek.railease.train.dto;

/** One row in the admin's train list: enough to scan, without the full seat map. */
public record TrainSummaryResponse(
        Long id,
        String number,
        String name,
        int coachCount,
        int seatCount,
        String origin,
        String destination,
        int stopCount
) {
}
