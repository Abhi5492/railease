package com.abhishek.railease.train;

import com.abhishek.railease.IntegrationTest;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TrainApiTest extends IntegrationTest {

    @Test
    void createsTrainWithCoachesAndSeats() throws Exception {
        postJson("/api/admin/trains", trainJson("12951", 2))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.number").value("12951"))
                .andExpect(jsonPath("$.coaches", hasSize(2)))
                .andExpect(jsonPath("$.coaches[0].classType").value("AC3"))
                .andExpect(jsonPath("$.coaches[0].seats[1].berthType").value("UPPER"));
    }

    @Test
    void blankNameReturnsFieldError() throws Exception {
        postJson("/api/admin/trains", """
                {"number":"1","name":"","coaches":[{"code":"B1","classType":"AC3",
                 "seats":[{"seatNumber":"1","berthType":"LOWER"}]}]}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fields.name").value("must not be blank"));
    }

    @Test
    void nestedSeatIsValidatedToo() throws Exception {
        postJson("/api/admin/trains", """
                {"number":"1","name":"X","coaches":[{"code":"B1","classType":"AC3",
                 "seats":[{"seatNumber":"","berthType":"LOWER"}]}]}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields['coaches[0].seats[0].seatNumber']").value("must not be blank"));
    }

    @Test
    void unknownEnumValueIsBadRequest() throws Exception {
        postJson("/api/admin/trains", """
                {"number":"1","name":"X","coaches":[{"code":"B1","classType":"SLEEPR",
                 "seats":[{"seatNumber":"1","berthType":"LOWER"}]}]}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void duplicateTrainNumberIsConflict() throws Exception {
        postJson("/api/admin/trains", trainJson("12951", 1)).andExpect(status().isCreated());
        postJson("/api/admin/trains", trainJson("12951", 1))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TRAIN_EXISTS"));
    }

    @Test
    void duplicateCoachCodeIsRejected() throws Exception {
        postJson("/api/admin/trains", """
                {"number":"1","name":"X","coaches":[
                  {"code":"B1","classType":"AC3","seats":[{"seatNumber":"1","berthType":"LOWER"}]},
                  {"code":"B1","classType":"AC3","seats":[{"seatNumber":"1","berthType":"LOWER"}]}]}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("DUPLICATE_COACH"));
    }

    @Test
    void missingTrainIs404() throws Exception {
        getJson("/api/admin/trains/999")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TRAIN_NOT_FOUND"));
    }

    /**
     * Regression guard for the N+1 fix (M1.3): reading a train must cost the SAME
     * number of queries whether it has 2 coaches or 12. If someone removes the
     * @EntityGraph or the batch size, this test fails.
     */
    @Test
    void readingATrainDoesNotGrowQueriesWithCoachCount() throws Exception {
        postJson("/api/admin/trains", trainJson("20001", 2));
        postJson("/api/admin/trains", trainJson("20002", 12));

        long small = statementsFor("/api/admin/trains/1");
        long large = statementsFor("/api/admin/trains/2");

        assertThat(large).isEqualTo(small);
        assertThat(large).isLessThanOrEqualTo(4);
    }

    @Test
    void listIsPaginatedAndFilterable() throws Exception {
        for (int i = 1; i <= 5; i++) postJson("/api/admin/trains", trainJson("5000" + i, 2));
        getJson("/api/admin/trains?size=2&page=1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].number").value("50003"))
                .andExpect(jsonPath("$.items[0].coachCount").value(2))
                .andExpect(jsonPath("$.items[0].seatCount").value(4))
                .andExpect(jsonPath("$.totalItems").value(5))
                .andExpect(jsonPath("$.totalPages").value(3));
        getJson("/api/admin/trains?q=50005").andExpect(jsonPath("$.items", hasSize(1)));
        getJson("/api/admin/trains?size=500").andExpect(status().isBadRequest());
    }

    /** Counting seats happens in SQL, so a bigger page doesn't mean more queries. */
    @Test
    void listQueryCountDoesNotGrowWithPageSize() throws Exception {
        for (int i = 1; i <= 8; i++) postJson("/api/admin/trains", trainJson("6000" + i, 3));
        long two = statementsFor("/api/admin/trains?size=2");
        long eight = statementsFor("/api/admin/trains?size=8");
        assertThat(eight).isEqualTo(two);
    }
}
