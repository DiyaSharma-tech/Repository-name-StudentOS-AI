package com.studentos.coding;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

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

    @Query("SELECT p FROM CodingProblem p WHERE p.active = true ORDER BY p.displayOrder ASC, p.id ASC")
    List<CodingProblem> findAllActive();

    @Query("""
            SELECT p.topic AS topic,
                   COUNT(p.id) AS total,
                   COUNT(CASE WHEN u.solved = true THEN p.id ELSE NULL END) AS solved
            FROM CodingProblem p
            LEFT JOIN UserCodingProgress u
                   ON u.problemId = p.id AND u.userId = :userId AND u.solved = true
            WHERE p.active = true
            GROUP BY p.topic
            ORDER BY p.topic
            """)
    List<CodingTopicProgressProjection> getTopicProgressCounts(@Param("userId") Long userId);
}
