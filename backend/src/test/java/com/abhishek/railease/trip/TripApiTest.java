package com.abhishek.railease.trip;

import com.abhishek.railease.IntegrationTest;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** "Today" is fixed to 2026-07-01 by TestcontainersConfiguration. */
class TripApiTest extends IntegrationTest {

    @Test
    void schedulesOneTripPerDayInclusive() throws Exception {
        trainWithRoute();
        postJson("/api/admin/trains/1/trips", """
                {"fromDate":"2026-07-10","toDate":"2026-07-16"}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(7))
                .andExpect(jsonPath("$.skipped").value(0));

        getJson("/api/admin/trains/1/trips?from=2026-07-01&to=2026-07-31")
                .andExpect(jsonPath("$", hasSize(7)))
                .andExpect(jsonPath("$[0].travelDate").value("2026-07-10"))
                .andExpect(jsonPath("$[0].status").value("SCHEDULED"));
    }

    @Test
    void schedulingIsIdempotent() throws Exception {
        trainWithRoute();
        postJson("/api/admin/trains/1/trips", """
                {"fromDate":"2026-07-10","toDate":"2026-07-16"}""");
        postJson("/api/admin/trains/1/trips", """
                {"fromDate":"2026-07-14","toDate":"2026-07-20"}""")
                .andExpect(jsonPath("$.created").value(4))   // 17, 18, 19, 20
                .andExpect(jsonPath("$.skipped").value(3));  // 14, 15, 16 already existed
    }

    @Test
    void rejectsPastDatesAndHugeRanges() throws Exception {
        trainWithRoute();
        postJson("/api/admin/trains/1/trips", """
                {"fromDate":"2026-06-30","toDate":"2026-07-02"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Can't schedule trips in the past"));
        postJson("/api/admin/trains/1/trips", """
                {"fromDate":"2026-07-01","toDate":"2027-07-01"}""")
                .andExpect(status().isBadRequest());
    }

    @Test
    void trainWithoutRouteCannotBeScheduled() throws Exception {
        postJson("/api/admin/trains", trainJson("30001", 1));
        postJson("/api/admin/trains/1/trips", """
                {"fromDate":"2026-07-10","toDate":"2026-07-11"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ROUTE_REQUIRED"));
    }
}
