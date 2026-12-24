package com.abhishek.railease.booking.dto;

import com.abhishek.railease.booking.Gender;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Body of POST /api/bookings. One passenger per seat, at most 6 per booking. */
public record CreateBookingRequest(
        @NotNull Long tripId,
        @NotNull @Min(1) Integer fromSequence,
        @NotNull @Min(2) Integer toSequence,
        @NotBlank @Email @Size(max = 255) String contactEmail,
        @NotNull @Size(min = 1, max = 6, message = "a booking has 1 to 6 passengers") List<@Valid PassengerDto> passengers
) {
    public record PassengerDto(
            @NotNull Long seatId,
            @NotBlank @Size(max = 100) String name,
            @NotNull @Min(1) @Max(120) Integer age,
            @NotNull Gender gender
    ) {
    }
}
