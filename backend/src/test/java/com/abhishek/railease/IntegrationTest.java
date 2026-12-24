package com.abhishek.railease;

import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * Base class for integration tests: the full Spring app + real Postgres, called
 * through MockMvc (real controllers, validation, exception handler — no HTTP socket).
 * Every test starts from empty tables, so tests can't affect each other.
 */
@SpringBootTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
public abstract class IntegrationTest {

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected JdbcTemplate jdbc;

    @Autowired
    protected EntityManagerFactory emf;

    @BeforeEach
    protected void cleanDatabase() {
        jdbc.execute("TRUNCATE booking_seat, booking, fare, trip, route_station, seat, coach, train, station RESTART IDENTITY CASCADE");
    }

    protected ResultActions postJson(String url, String json) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    protected ResultActions putJson(String url, String json) throws Exception {
        return mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    protected ResultActions getJson(String url) throws Exception {
        return mvc.perform(get(url));
    }

    /** How many SQL statements one GET runs (Hibernate statistics). */
    protected long statementsFor(String url) throws Exception {
        Statistics stats = emf.unwrap(SessionFactory.class).getStatistics();
        stats.clear();
        getJson(url).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk());
        return stats.getPrepareStatementCount();
    }

    // ----- small fixtures shared by tests -----

    protected static String trainJson(String number, int coaches) {
        StringBuilder sb = new StringBuilder("{\"number\":\"" + number + "\",\"name\":\"Test Express\",\"coaches\":[");
        for (int i = 1; i <= coaches; i++) {
            if (i > 1) sb.append(',');
            sb.append("{\"code\":\"B").append(i).append("\",\"classType\":\"AC3\",\"seats\":[")
              .append("{\"seatNumber\":\"1\",\"berthType\":\"LOWER\"},{\"seatNumber\":\"2\",\"berthType\":\"UPPER\"}]}");
        }
        return sb.append("]}").toString();
    }

    protected void createStations(String... codes) throws Exception {
        for (String code : codes) {
            postJson("/api/admin/stations",
                    "{\"code\":\"" + code + "\",\"name\":\"" + code + " Junction\",\"city\":\"" + code + " City\"}");
        }
    }

    /** Creates stations A, B, C and a 2-coach train with route A → B → C. Returns the train id (1). */
    protected long trainWithRoute() throws Exception {
        createStations("AAA", "BBB", "CCC");
        postJson("/api/admin/trains", trainJson("10001", 2));
        putJson("/api/admin/trains/1/route", """
                {"stops":[
                  {"stationCode":"AAA","distanceKm":0,"departureTime":"10:00"},
                  {"stationCode":"BBB","distanceKm":120,"arrivalTime":"12:00","departureTime":"12:05"},
                  {"stationCode":"CCC","distanceKm":300,"arrivalTime":"15:00"}]}""");
        return 1L;
    }
}
