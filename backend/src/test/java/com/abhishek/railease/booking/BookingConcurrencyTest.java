package com.abhishek.railease.booking;

import com.abhishek.railease.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * THE M3 EXPERIMENT: 50 people press "Book" on the same seat at the same instant.
 *
 * Real HTTP requests on a real Tomcat (RANDOM_PORT), so they run on separate server
 * threads with separate DB transactions — exactly like production. A CountDownLatch
 * holds every thread at the gate, then releases them together.
 *
 * Today (naive check-then-act) MORE THAN ONE request succeeds: the seat is sold
 * several times. This test asserts that bug on purpose, as living documentation.
 * M4 flips the assertion to "exactly 1 success, 49 × 409, 0 duplicates".
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class BookingConcurrencyTest {

    private static final int USERS = 50;

    @LocalServerPort
    int port;

    @Autowired
    JdbcTemplate jdbc;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void naiveBookingSellsTheSameSeatMoreThanOnce() throws Exception {
        setUpOneTrip();

        String body = """
                {"tripId":1,"fromSequence":1,"toSequence":2,"contactEmail":"racer@example.com",
                 "passengers":[{"seatId":1,"name":"Racer","age":30,"gender":"MALE"}]}""";

        CountDownLatch gate = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        try (ExecutorService pool = Executors.newFixedThreadPool(USERS)) {
            for (int i = 0; i < USERS; i++) {
                results.add(pool.submit(() -> {
                    gate.await();                       // everyone waits here...
                    return post("/api/bookings", body);
                }));
            }
            gate.countDown();                           // ...and goes at once
        }

        int created = 0, conflicts = 0;
        for (Future<Integer> f : results) {
            int code = f.get();
            if (code == 201) created++;
            else if (code == 409) conflicts++;
        }
        Integer rows = jdbc.queryForObject("SELECT COUNT(*) FROM booking_seat WHERE seat_id = 1", Integer.class);
        System.out.printf("%n=== RACE RESULT: %d × 201 Created, %d × 409 Conflict, %d booking rows for ONE seat ===%n%n",
                created, conflicts, rows);

        // The bug, proven: one seat, several confirmed bookings.
        assertThat(created).isGreaterThan(1);
        assertThat(rows).isEqualTo(created);
    }

    private void setUpOneTrip() throws Exception {
        jdbc.execute("TRUNCATE booking_seat, booking, fare, trip, route_station, seat, coach, train, station RESTART IDENTITY CASCADE");
        post("/api/admin/stations", "{\"code\":\"AAA\",\"name\":\"A\",\"city\":\"A\"}");
        post("/api/admin/stations", "{\"code\":\"BBB\",\"name\":\"B\",\"city\":\"B\"}");
        post("/api/admin/trains", """
                {"number":"90001","name":"Race Express","coaches":[{"code":"B1","classType":"AC3",
                 "seats":[{"seatNumber":"1","berthType":"LOWER"}]}]}""");
        put("/api/admin/trains/1/route", """
                {"stops":[{"stationCode":"AAA","distanceKm":0,"departureTime":"10:00"},
                          {"stationCode":"BBB","distanceKm":100,"arrivalTime":"12:00"}]}""");
        put("/api/admin/trains/1/fares", """
                {"fares":[{"classType":"AC3","fromSequence":1,"toSequence":2,"amount":500}]}""");
        post("/api/admin/trains/1/trips", "{\"fromDate\":\"2026-07-10\",\"toDate\":\"2026-07-10\"}");
    }

    private int post(String path, String json) throws Exception {
        return send(HttpRequest.newBuilder(uri(path)).POST(HttpRequest.BodyPublishers.ofString(json)));
    }

    private int put(String path, String json) throws Exception {
        return send(HttpRequest.newBuilder(uri(path)).PUT(HttpRequest.BodyPublishers.ofString(json)));
    }

    private int send(HttpRequest.Builder b) throws Exception {
        return http.send(b.header("Content-Type", "application/json").build(), HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }
}
