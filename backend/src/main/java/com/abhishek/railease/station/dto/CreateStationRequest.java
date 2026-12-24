package com.abhishek.railease.station.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Body of POST /api/admin/stations. Codes are 2–10 letters/digits, like 'NDLS'. */
public record CreateStationRequest(
        @NotBlank @Pattern(regexp = "[A-Za-z0-9]{2,10}", message = "must be 2-10 letters or digits") String code,
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 100) String city
) {
}
