package com.abhishek.railease.train;

import com.abhishek.railease.IntegrationTest;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TrainApiTest extends IntegrationTest {

    @Autowired
    EntityManagerFactory emf;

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

    private long statementsFor(String url) throws Exception {
        Statistics stats = emf.unwrap(SessionFactory.class).getStatistics();
        stats.clear();
        getJson(url).andExpect(status().isOk());
        return stats.getPrepareStatementCount();
    }
}
