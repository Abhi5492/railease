package com.abhishek.railease.booking.dto;

import com.abhishek.railease.booking.BookingStatus;
import com.abhishek.railease.booking.Gender;
import com.abhishek.railease.train.BerthType;
import com.abhishek.railease.train.ClassType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Everything printed on the ticket. */
public record BookingResponse(
        String pnr,
        BookingStatus status,
        String trainNumber,
        String trainName,
        Stop from,
        Stop to,
        int durationMinutes,
        String contactEmail,
        BigDecimal totalAmount,
        Instant createdAt,
        List<Passenger> passengers
) {
    public record Stop(String code, String name, String city, LocalDate date, LocalTime time) {
    }

    public record Passenger(String name, int age, Gender gender, String coach, String seatNumber,
                            BerthType berthType, ClassType classType, BigDecimal fare) {
    }
}
