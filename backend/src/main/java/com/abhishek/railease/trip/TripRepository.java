package com.abhishek.railease.trip;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TripRepository extends JpaRepository<Trip, Long> {

    Optional<Trip> findByTrainIdAndTravelDateAndStatus(Long trainId, LocalDate travelDate, TripStatus status);

    List<Trip> findByTrainIdAndTravelDateBetweenOrderByTravelDate(Long trainId, LocalDate from, LocalDate to);

    /** Only the dates (not whole entities) — all we need to skip already-scheduled days. */
    @Query("SELECT t.travelDate FROM Trip t WHERE t.train.id = :trainId AND t.travelDate BETWEEN :from AND :to")
    List<LocalDate> findScheduledDates(@Param("trainId") Long trainId,
                                       @Param("from") LocalDate from,
                                       @Param("to") LocalDate to);
}
