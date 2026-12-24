package com.abhishek.railease.train;

import com.abhishek.railease.IntegrationTest;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RouteAndFareApiTest extends IntegrationTest {

    @Test
    void routeIsStoredInOrderWithSequenceAssignedByServer() throws Exception {
        trainWithRoute();
        getJson("/api/admin/trains/1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.route", hasSize(3)))
                .andExpect(jsonPath("$.route[0].stationCode").value("AAA"))
                .andExpect(jsonPath("$.route[0].sequence").value(1))
                .andExpect(jsonPath("$.route[0].arrivalTime").doesNotExist())
                .andExpect(jsonPath("$.route[2].stationCode").value("CCC"))
                .andExpect(jsonPath("$.route[2].departureTime").doesNotExist());
    }

    @Test
    void replacingARouteDoesNotHitUniqueSequenceConstraint() throws Exception {
        trainWithRoute();
        createStations("DDD");
        putJson("/api/admin/trains/1/route", """
                {"stops":[
                  {"stationCode":"DDD","distanceKm":0,"departureTime":"08:00"},
                  {"stationCode":"AAA","distanceKm":50,"arrivalTime":"09:00"}]}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.route", hasSize(2)))
                .andExpect(jsonPath("$.route[0].stationCode").value("DDD"));
    }

    @Test
    void duplicateStationIsRejected() throws Exception {
        trainWithRoute();
        putJson("/api/admin/trains/1/route", """
                {"stops":[
                  {"stationCode":"AAA","distanceKm":0,"departureTime":"08:00"},
                  {"stationCode":"aaa","distanceKm":50,"arrivalTime":"09:00"}]}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("DUPLICATE_STATION"));
    }

    @Test
    void unknownStationsAreAllListed() throws Exception {
        trainWithRoute();
        putJson("/api/admin/trains/1/route", """
                {"stops":[
                  {"stationCode":"AAA","distanceKm":0,"departureTime":"08:00"},
                  {"stationCode":"ZZZ","distanceKm":50,"arrivalTime":"09:00","departureTime":"09:05"},
                  {"stationCode":"YYY","distanceKm":90,"arrivalTime":"10:00"}]}""")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Unknown station code(s): ZZZ, YYY"));
    }

    @Test
    void distancesMustIncrease() throws Exception {
        trainWithRoute();
        putJson("/api/admin/trains/1/route", """
                {"stops":[
                  {"stationCode":"AAA","distanceKm":0,"departureTime":"08:00"},
                  {"stationCode":"BBB","distanceKm":0,"arrivalTime":"09:00"}]}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_ROUTE"));
    }

    @Test
    void faresAreSavedWithStationNames() throws Exception {
        trainWithRoute();
        putJson("/api/admin/trains/1/fares", """
                {"fares":[{"classType":"AC3","fromSequence":1,"toSequence":3,"amount":1250.50}]}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].fromStation").value("AAA"))
                .andExpect(jsonPath("$[0].toStation").value("CCC"))
                .andExpect(jsonPath("$[0].amount").value(1250.50));
    }

    @Test
    void fareBeyondRouteOrForMissingClassIsRejected() throws Exception {
        trainWithRoute();
        putJson("/api/admin/trains/1/fares", """
                {"fares":[{"classType":"AC3","fromSequence":1,"toSequence":9,"amount":100}]}""")
                .andExpect(status().isBadRequest());
        putJson("/api/admin/trains/1/fares", """
                {"fares":[{"classType":"SLEEPER","fromSequence":1,"toSequence":2,"amount":100}]}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Train has no SLEEPER coaches"));
    }
}
