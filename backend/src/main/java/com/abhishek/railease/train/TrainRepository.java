package com.abhishek.railease.train;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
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

    /**
     * Fixes the N+1 problem when reading a full train.
     *
     * Plain findById() runs: 1 query for the train, 1 for its coaches, then 1 PER COACH
     * for seats (a 20-coach train = 22 queries). @EntityGraph tells Hibernate to load
     * 'coaches' in the SAME query via a LEFT JOIN. Seats are then loaded for all coaches
     * at once by hibernate.default_batch_fetch_size (application.yml): one
     * "WHERE coach_id IN (...)" query instead of one per coach.
     *
     * Why not also put "coaches.seats" in the graph? Fetching two List collections
     * in one join throws MultipleBagFetchException (and would multiply rows:
     * coaches × seats). Join one level, batch the next — a common, safe pattern.
     */
    @EntityGraph(attributePaths = "coaches")
    Optional<Train> findWithCoachesById(Long id);

    /**
     * Admin list filter. Spring turns the Pageable into LIMIT/OFFSET plus a separate
     * COUNT(*) query for the total, so only one page of rows ever leaves the database.
     */
    Page<Train> findByNumberContainingIgnoreCaseOrNameContainingIgnoreCase(String number, String name, Pageable pageable);
}
