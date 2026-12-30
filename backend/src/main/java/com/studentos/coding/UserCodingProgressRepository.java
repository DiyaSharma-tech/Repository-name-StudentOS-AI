package com.studentos.coding;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserCodingProgressRepository extends JpaRepository<UserCodingProgress, Long> {

    Optional<UserCodingProgress> findByUserIdAndProblemId(Long userId, Long problemId);

    List<UserCodingProgress> findByUserId(Long userId);

    List<UserCodingProgress> findByUserIdAndSolvedTrue(Long userId);

    long countByUserIdAndSolvedTrue(Long userId);

    @Query("SELECT COUNT(u) FROM UserCodingProgress u JOIN CodingProblem p ON p.id = u.problemId "
            + "WHERE u.userId = :userId AND u.solved = true AND p.difficulty = :difficulty")
    long countSolvedByDifficulty(@Param("userId") Long userId, @Param("difficulty") CodingProblem.Difficulty difficulty);
}
