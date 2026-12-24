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

    /** status: AVAILABLE for now; HELD (M6) and BOOKED (M3) come later. */
    public record SeatState(Long seatId, String seatNumber, BerthType berthType, String status) {
    }
}
