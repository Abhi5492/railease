package com.abhishek.railease.search;

import com.abhishek.railease.IntegrationTest;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SearchApiTest extends IntegrationTest {

    /** Overnight route: AAA 22:00 → BBB 23:30/23:35 → CCC 02:00 (next day). */
    private void overnightTrain() throws Exception {
        createStations("AAA", "BBB", "CCC");
        postJson("/api/admin/trains", trainJson("40001", 2));
        putJson("/api/admin/trains/1/route", """
                {"stops":[
                  {"stationCode":"AAA","distanceKm":0,"departureTime":"22:00"},
                  {"stationCode":"BBB","distanceKm":100,"arrivalTime":"23:30","departureTime":"23:35"},
                  {"stationCode":"CCC","distanceKm":250,"arrivalTime":"02:00"}]}""");
        putJson("/api/admin/trains/1/fares", """
                {"fares":[{"classType":"AC3","fromSequence":1,"toSequence":3,"amount":900}]}""");
        postJson("/api/admin/trains/1/trips", """
                {"fromDate":"2026-07-10","toDate":"2026-07-10"}""");
    }

    @Test
    void findsTrainWithOvernightArrivalAndFare() throws Exception {
        overnightTrain();
        getJson("/api/trains/search?from=aaa&to=CCC&date=2026-07-10")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].trainNumber").value("40001"))
                .andExpect(jsonPath("$[0].from.date").value("2026-07-10"))
                .andExpect(jsonPath("$[0].to.date").value("2026-07-11"))
                .andExpect(jsonPath("$[0].durationMinutes").value(240))
                .andExpect(jsonPath("$[0].distanceKm").value(250))
                .andExpect(jsonPath("$[0].classes[0].classType").value("AC3"))
                .andExpect(jsonPath("$[0].classes[0].totalSeats").value(4))
                .andExpect(jsonPath("$[0].classes[0].fare").value(900));
    }

    @Test
    void wrongDirectionOrDateFindsNothing() throws Exception {
        overnightTrain();
        getJson("/api/trains/search?from=CCC&to=AAA&date=2026-07-10").andExpect(jsonPath("$", hasSize(0)));
        getJson("/api/trains/search?from=AAA&to=CCC&date=2026-07-11").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void seatMapListsEverySeatAsAvailable() throws Exception {
        overnightTrain();
        getJson("/api/trips/1/seatmap")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.coaches", hasSize(2)))
                .andExpect(jsonPath("$.coaches[0].seats[0].status").value("AVAILABLE"));
        getJson("/api/trips/99/seatmap").andExpect(status().isNotFound());
    }
}
