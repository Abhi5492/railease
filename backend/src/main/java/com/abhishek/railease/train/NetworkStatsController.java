package com.abhishek.railease.train;

import com.abhishek.railease.station.StationService;
import com.abhishek.railease.trip.TripService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/** GET /api/admin/stats — headline numbers for the console. Each is one COUNT query. */
@RestController
public class NetworkStatsController {

    private final TrainService trainService;
    private final StationService stationService;
    private final TripService tripService;

    public NetworkStatsController(TrainService trainService, StationService stationService, TripService tripService) {
        this.trainService = trainService;
        this.stationService = stationService;
        this.tripService = tripService;
    }

    @GetMapping("/api/admin/stats")
    public Map<String, Long> stats() {
        Map<String, Long> out = new LinkedHashMap<>(trainService.totals());
        out.put("stations", stationService.count());
        out.put("upcomingTrips", tripService.countUpcoming());
        return out;
    }
}
