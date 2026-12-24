package com.abhishek.railease.booking;

import com.abhishek.railease.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Single-user booking behaviour. Concurrency lives in BookingConcurrencyTest. */
class BookingApiTest extends IntegrationTest {

    @BeforeEach
    void bookableTrip() throws Exception {
        trainWithRoute(); // stations AAA → BBB → CCC, 2 AC3 coaches × 2 seats (seat ids 1-4)
        putJson("/api/admin/trains/1/fares", """
                {"fares":[{"classType":"AC3","fromSequence":1,"toSequence":3,"amount":1500}]}""");
        postJson("/api/admin/trains/1/trips", """
                {"fromDate":"2026-07-10","toDate":"2026-07-10"}""");
    }

    private String booking(long... seatIds) {
        StringBuilder p = new StringBuilder();
        for (int i = 0; i < seatIds.length; i++) {
            if (i > 0) p.append(',');
            p.append("{\"seatId\":").append(seatIds[i]).append(",\"name\":\"Passenger ").append(i + 1)
             .append("\",\"age\":30,\"gender\":\"FEMALE\"}");
        }
        return "{\"tripId\":1,\"fromSequence\":1,\"toSequence\":3,\"contactEmail\":\"Asha@Example.com\",\"passengers\":[" + p + "]}";
    }

    @Test
    void booksSeatsAndPricesEachOne() throws Exception {
        postJson("/api/bookings", booking(1, 2))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pnr").isString())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.totalAmount").value(3000))
                .andExpect(jsonPath("$.contactEmail").value("asha@example.com"))
                .andExpect(jsonPath("$.from.code").value("AAA"))
                .andExpect(jsonPath("$.to.code").value("CCC"))
                .andExpect(jsonPath("$.passengers", hasSize(2)))
                .andExpect(jsonPath("$.passengers[0].coach").value("B1"))
                .andExpect(jsonPath("$.passengers[0].fare").value(1500));
    }

    @Test
    void bookedSeatIsRejectedForTheNextPerson() throws Exception {
        postJson("/api/bookings", booking(1)).andExpect(status().isCreated());
        postJson("/api/bookings", booking(1))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SEAT_UNAVAILABLE"));
    }

    @Test
    void seatMapAndSearchReflectBookings() throws Exception {
        postJson("/api/bookings", booking(1, 2));
        getJson("/api/trips/1/seatmap")
                .andExpect(jsonPath("$.coaches[0].seats[0].status").value("BOOKED"))
                .andExpect(jsonPath("$.coaches[1].seats[0].status").value("AVAILABLE"));
        getJson("/api/trains/search?from=AAA&to=CCC&date=2026-07-10")
                .andExpect(jsonPath("$[0].classes[0].totalSeats").value(4))
                .andExpect(jsonPath("$[0].classes[0].availableSeats").value(2));
    }

    @Test
    void cancellingFreesTheSeatAndNeedsTheRightEmail() throws Exception {
        String pnr = com.jayway.jsonpath.JsonPath.read(
                postJson("/api/bookings", booking(1)).andReturn().getResponse().getContentAsString(), "$.pnr");

        postJson("/api/bookings/" + pnr + "/cancel", "{\"contactEmail\":\"someone@else.com\"}")
                .andExpect(status().isNotFound());
        postJson("/api/bookings/" + pnr + "/cancel", "{\"contactEmail\":\"asha@example.com\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        postJson("/api/bookings/" + pnr + "/cancel", "{\"contactEmail\":\"asha@example.com\"}")
                .andExpect(status().isConflict());

        postJson("/api/bookings", booking(1)).andExpect(status().isCreated());
    }

    @Test
    void myTripsListsBookingsByEmail() throws Exception {
        postJson("/api/bookings", booking(1));
        postJson("/api/bookings", booking(2));
        getJson("/api/bookings?email=ASHA@example.com").andExpect(jsonPath("$", hasSize(2)));
        getJson("/api/bookings?email=nobody@example.com").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void invalidRequestsAreRejected() throws Exception {
        postJson("/api/bookings", booking(1, 1))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("DUPLICATE_SEAT"));
        postJson("/api/bookings", booking(1).replace("Asha@Example.com", "not-an-email"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.contactEmail").exists());
        postJson("/api/bookings", booking(99))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SEAT_NOT_ON_TRAIN"));
        postJson("/api/bookings", booking(1).replace("\"toSequence\":3", "\"toSequence\":2"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("FARE_NOT_FOUND"));
    }
}
