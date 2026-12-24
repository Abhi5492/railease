package com.abhishek.railease.station;

import com.abhishek.railease.IntegrationTest;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class StationApiTest extends IntegrationTest {

    @Test
    void codeIsStoredUpperCaseAndDuplicatesConflict() throws Exception {
        postJson("/api/admin/stations", """
                {"code":"ndls","name":"New Delhi","city":"Delhi"}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("NDLS"));
        postJson("/api/admin/stations", """
                {"code":"NDLS","name":"Again","city":"Delhi"}""")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STATION_EXISTS"));
    }

    @Test
    void autocompleteMatchesCodeNameOrCity() throws Exception {
        postJson("/api/admin/stations", """
                {"code":"BCT","name":"Mumbai Central","city":"Mumbai"}""");
        postJson("/api/admin/stations", """
                {"code":"NDLS","name":"New Delhi","city":"Delhi"}""");

        getJson("/api/stations?q=mum").andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].code").value("BCT"));
        getJson("/api/stations?q=ndl").andExpect(jsonPath("$[0].code").value("NDLS"));
        getJson("/api/stations").andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void invalidCodeIsRejected() throws Exception {
        postJson("/api/admin/stations", """
                {"code":"N D","name":"X","city":"Y"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.code").exists());
    }
}
