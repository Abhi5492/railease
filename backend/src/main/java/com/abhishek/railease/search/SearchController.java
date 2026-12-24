package com.abhishek.railease.search;

import com.abhishek.railease.search.dto.SearchResult;
import com.abhishek.railease.search.dto.SeatMapResponse;
import com.abhishek.railease.train.ClassType;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Public, read-only endpoints used by the traveler's booking flow. */
@RestController
public class SearchController {

    private final SearchService searchService;

    public SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    /** GET /api/trains/search?from=NDLS&to=BCT&date=2026-08-01 */
    @GetMapping("/api/trains/search")
    public List<SearchResult> search(@RequestParam String from,
                                     @RequestParam String to,
                                     @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return searchService.search(from, to, date);
    }

    /** GET /api/trips/{id}/seatmap?classType=AC3 (classType optional) */
    @GetMapping("/api/trips/{tripId}/seatmap")
    public SeatMapResponse seatMap(@PathVariable Long tripId, @RequestParam(required = false) ClassType classType) {
        return searchService.seatMap(tripId, classType);
    }
}
