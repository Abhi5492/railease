package com.abhishek.railease.station;

import com.abhishek.railease.station.dto.CreateStationRequest;
import com.abhishek.railease.station.dto.StationResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Admin creates stations; anyone can list/search them (the search screen's
 * From/To autocomplete calls GET /api/stations?q=del).
 */
@RestController
public class StationController {

    private final StationService stationService;

    public StationController(StationService stationService) {
        this.stationService = stationService;
    }

    @PostMapping("/api/admin/stations")
    @ResponseStatus(HttpStatus.CREATED)
    public StationResponse create(@Valid @RequestBody CreateStationRequest request) {
        return stationService.create(request);
    }

    @GetMapping("/api/stations")
    public List<StationResponse> list(@RequestParam(required = false) String q) {
        return stationService.list(q);
    }
}
