package com.studentos.coding;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CodingProblemRepository extends JpaRepository<CodingProblem, Long> {

    @Query("SELECT p FROM CodingProblem p WHERE p.active = true "
            + "AND (:difficulty IS NULL OR p.difficulty = :difficulty) "
            + "AND (:topic IS NULL OR p.topic = :topic) "
            + "AND (:search IS NULL OR LOWER(p.title) LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(p.slug) LIKE LOWER(CONCAT('%', :search, '%'))) "
            + "ORDER BY p.displayOrder ASC, p.id ASC")
    Page<CodingProblem> search(@Param("difficulty") CodingProblem.Difficulty difficulty,
                               @Param("topic") CodingProblem.Topic topic,
                               @Param("search") String search,
                               Pageable pageable);


    @Query("SELECT p.id as problemId, p.title as title FROM CodingProblem p "
            + "WHERE p.active = true "
            + "AND (:difficulty IS NULL OR p.difficulty = :difficulty) "
            + "AND NOT EXISTS (SELECT u.id FROM UserCodingProgress u "
            + "WHERE u.userId = :userId AND u.problemId = p.id AND u.solved = true) "
            + "ORDER BY p.displayOrder ASC, p.id ASC")
    Optional<NextCodingProblemProjection> findFirstUnsolvedActiveForUser(
            @Param("userId") Long userId,
            @Param("difficulty") CodingProblem.Difficulty difficulty);

    @Query("SELECT p FROM CodingProblem p WHERE p.active = true ORDER BY p.displayOrder ASC, p.id ASC")
    List<CodingProblem> findAllActive();
}
