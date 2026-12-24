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
     */
    @Query("""
            SELECT f, t FROM RouteStation f, RouteStation t
            WHERE f.train = t.train
              AND f.station.code = :from
              AND t.station.code = :to
              AND f.sequence < t.sequence
            """)
    List<RouteStation[]> findConnections(@Param("from") String fromCode, @Param("to") String toCode);
}
