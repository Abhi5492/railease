package com.abhishek.railease.trip;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface TripRepository extends JpaRepository<Trip, Long> {

    List<Trip> findByTrainIdAndTravelDateBetweenOrderByTravelDate(Long trainId, LocalDate from, LocalDate to);

    /** Only the dates (not whole entities) — all we need to skip already-scheduled days. */
    @Query("SELECT t.travelDate FROM Trip t WHERE t.train.id = :trainId AND t.travelDate BETWEEN :from AND :to")
    List<LocalDate> findScheduledDates(@Param("trainId") Long trainId,
                                       @Param("from") LocalDate from,
                                       @Param("to") LocalDate to);

    /**
     * Search: candidate trips for ALL matching trains in one query. Overnight trains may
     * need different dates (the trip started the day before), so we pass every date
     * needed and match (train, date) pairs in memory. One query instead of one per train.
     */
    @Query("""
            SELECT t FROM Trip t
            WHERE t.train.id IN :trainIds AND t.travelDate IN :dates AND t.status = :status
            """)
    List<Trip> findForSearch(@Param("trainIds") Collection<Long> trainIds,
                             @Param("dates") Collection<LocalDate> dates,
                             @Param("status") TripStatus status);

    long countByTravelDateGreaterThanEqual(LocalDate date);
}
