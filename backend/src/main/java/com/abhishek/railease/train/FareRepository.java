package com.abhishek.railease.train;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface FareRepository extends JpaRepository<Fare, Long> {

    List<Fare> findByTrainIdOrderByClassTypeAscFromSequenceAscToSequenceAsc(Long trainId);

    /**
     * Bulk delete: ONE "DELETE ... WHERE train_id = ?" statement, run immediately.
     * (A derived deleteByTrainId would load every fare and delete them one by one.)
     */
    @Modifying
    @Query("DELETE FROM Fare f WHERE f.train.id = :trainId")
    void deleteAllByTrainId(@Param("trainId") Long trainId);
}
