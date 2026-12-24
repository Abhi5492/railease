package com.abhishek.railease.station;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface StationRepository extends JpaRepository<Station, Long> {

    boolean existsByCode(String code);

    List<Station> findByCodeIn(Collection<String> codes);

    List<Station> findAllByOrderByCodeAsc();

    /**
     * Autocomplete: match the start of the code, or any part of the name/city,
     * case-insensitively. Exact code matches sort first, then by name.
     */
    @Query("""
            SELECT s FROM Station s
            WHERE UPPER(s.code) LIKE CONCAT(:q, '%')
               OR UPPER(s.name) LIKE CONCAT('%', :q, '%')
               OR UPPER(s.city) LIKE CONCAT('%', :q, '%')
            ORDER BY CASE WHEN UPPER(s.code) = :q THEN 0 ELSE 1 END, s.name
            """)
    List<Station> search(@Param("q") String upperQuery);
}
