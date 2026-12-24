package com.abhishek.railease.trip;

import com.abhishek.railease.trip.dto.ScheduleTripsRequest;
import com.abhishek.railease.trip.dto.ScheduleTripsResponse;
import com.abhishek.railease.trip.dto.TripResponse;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin/trains/{trainId}/trips")
public class TripController {

    private final TripService tripService;

    public TripController(TripService tripService) {
        this.tripService = tripService;
    }

    /** Returns 200 (not 201): the call may create nothing if every day already has a trip. */
    @PostMapping
    public ScheduleTripsResponse schedule(@PathVariable Long trainId, @Valid @RequestBody ScheduleTripsRequest request) {
        return tripService.schedule(trainId, request);
    }

    /** ?from=2026-08-01&to=2026-08-31 — both optional (default: next 30 days). */
    @GetMapping
    public List<TripResponse> list(@PathVariable Long trainId,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return tripService.list(trainId, from, to);
    }
}
