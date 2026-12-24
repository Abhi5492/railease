package com.abhishek.railease.train;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface FareRepository extends JpaRepository<Fare, Long> {

    List<Fare> findByTrainIdOrderByClassTypeAscFromSequenceAscToSequenceAsc(Long trainId);

    Optional<Fare> findByTrainIdAndClassTypeAndFromSequenceAndToSequence(Long trainId, ClassType classType, int from, int to);

    /** Search: fares for many trains in one query; exact (from, to) pairs are matched in memory. */
    @Query("""
            SELECT f FROM Fare f
            WHERE f.train.id IN :trainIds AND f.fromSequence IN :froms AND f.toSequence IN :tos
            """)
    List<Fare> findForSearch(@Param("trainIds") Collection<Long> trainIds,
                             @Param("froms") Collection<Integer> froms,
                             @Param("tos") Collection<Integer> tos);

    /**
     * Bulk delete: ONE "DELETE ... WHERE train_id = ?" statement, run immediately.
     * (A derived deleteByTrainId would load every fare and delete them one by one.)
     */
    @Modifying
    @Query("DELETE FROM Fare f WHERE f.train.id = :trainId")
    void deleteAllByTrainId(@Param("trainId") Long trainId);
}
