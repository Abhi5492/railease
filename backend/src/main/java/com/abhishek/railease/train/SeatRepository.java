package com.abhishek.railease.train;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface SeatRepository extends JpaRepository<Seat, Long> {

    @Query("SELECT s FROM Seat s JOIN FETCH s.coach WHERE s.id IN :ids")
    List<Seat> findWithCoachByIdIn(@Param("ids") Collection<Long> ids);
}
