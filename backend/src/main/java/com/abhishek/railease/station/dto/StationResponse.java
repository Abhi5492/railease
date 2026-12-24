package com.abhishek.railease.station.dto;

import com.abhishek.railease.station.Station;

public record StationResponse(Long id, String code, String name, String city) {

    public static StationResponse from(Station s) {
        return new StationResponse(s.getId(), s.getCode(), s.getName(), s.getCity());
    }
}
