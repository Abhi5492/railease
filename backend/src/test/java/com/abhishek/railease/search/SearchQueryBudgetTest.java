package com.abhishek.railease.search;

import com.abhishek.railease.IntegrationTest;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Regression guard for the M2 search fix: the number of SQL statements must NOT grow
 * with the number of matching trains. The first version ran ~2.5 queries per result.
 */
class SearchQueryBudgetTest extends IntegrationTest {

    private void trainsOnSameRoute(int count) throws Exception {
        for (int i = 1; i <= count; i++) {
            postJson("/api/admin/trains", trainJson("7000" + i, 2));
            putJson("/api/admin/trains/" + i + "/route", """
                    {"stops":[
                      {"stationCode":"AAA","distanceKm":0,"departureTime":"%02d:00"},
                      {"stationCode":"BBB","distanceKm":200,"arrivalTime":"23:30"}]}""".formatted(6 + i));
            putJson("/api/admin/trains/" + i + "/fares", """
                    {"fares":[{"classType":"AC3","fromSequence":1,"toSequence":2,"amount":500}]}""");
            postJson("/api/admin/trains/" + i + "/trips", """
                    {"fromDate":"2026-07-10","toDate":"2026-07-10"}""");
        }
    }

    @Test
    void queryCountIsTheSameForOneOrManyTrains() throws Exception {
        createStations("AAA", "BBB");
        trainsOnSameRoute(1);
        long one = statementsFor("/api/trains/search?from=AAA&to=BBB&date=2026-07-10");

        cleanDatabase();
        createStations("AAA", "BBB");
        trainsOnSameRoute(6);
        long six = statementsFor("/api/trains/search?from=AAA&to=BBB&date=2026-07-10");

        assertThat(six).isEqualTo(one);
        assertThat(six).isLessThanOrEqualTo(7);
    }
}
