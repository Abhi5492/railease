package com.abhishek.railease.train;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * A Spring Data JPA repository. You write an INTERFACE; Spring generates the
 * implementation at runtime. Extending JpaRepository<Train, Long> gives you
 * save(), findById(), findAll(), deleteById(), etc. for free — no SQL needed.
 *
 * The two methods below are "derived queries": Spring parses the METHOD NAME
 * and writes the query for you. existsByNumber → SELECT ... WHERE number = ?.
 */
public interface TrainRepository extends JpaRepository<Train, Long> {

    boolean existsByNumber(String number);

    Optional<Train> findByNumber(String number);
}
