package com.abhishek.railease.train;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface CoachRepository extends JpaRepository<Coach, Long> {

    /** One query for any number of trains: SELECT ... GROUP BY train_id, class_type. */
    @Query("""
            SELECT new com.abhishek.railease.train.SeatCount(c.train.id, c.classType, COUNT(DISTINCT c.id), COUNT(s.id))
            FROM Coach c JOIN c.seats s
            WHERE c.train.id IN :trainIds
            GROUP BY c.train.id, c.classType
            """)
    List<SeatCount> countSeats(@Param("trainIds") Collection<Long> trainIds);
}
