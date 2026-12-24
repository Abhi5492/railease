package com.abhishek.railease.train;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RouteStationRepository extends JpaRepository<RouteStation, Long> {

    /**
     * The heart of search: every pair of stops (from, to) on the SAME train where
     * 'from' comes before 'to'. A self-join of route_station on train_id.
     * Each result row is [fromStop, toStop].
     *
     * JOIN FETCH loads the stations and the train in this same query. Without it,
     * reading fromStop.getStation() for each row would fire extra queries (N+1).
     */
    @Query("""
            SELECT f, t FROM RouteStation f
              JOIN FETCH f.station fs
              JOIN FETCH f.train tr
              JOIN RouteStation t ON t.train = f.train
              JOIN FETCH t.station ts
            WHERE fs.code = :from
              AND ts.code = :to
              AND f.sequence < t.sequence
            """)
    List<Object[]> findConnections(@Param("from") String fromCode, @Param("to") String toCode);
}
