package com.abhishek.railease.search.dto;

import com.abhishek.railease.train.BerthType;
import com.abhishek.railease.train.ClassType;

import java.time.LocalDate;
import java.util.List;

public record SeatMapResponse(
        Long tripId,
        String trainNumber,
        String trainName,
        LocalDate travelDate,
        List<CoachMap> coaches
) {
    public record CoachMap(String code, ClassType classType, List<SeatState> seats) {
    }

    /** status: AVAILABLE or BOOKED; HELD arrives with seat holds (M6). */
    public record SeatState(Long seatId, String seatNumber, BerthType berthType, String status) {
    }
}
