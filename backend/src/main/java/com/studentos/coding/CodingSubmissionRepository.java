package com.studentos.coding;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CodingSubmissionRepository extends JpaRepository<CodingSubmission, Long> {

    @Query("SELECT COUNT(c) FROM CodingSubmission c WHERE c.userId = :userId "
            + "AND (c.status = com.studentos.coding.CodingSubmission.Status.SOLVED "
            + "OR c.status = com.studentos.coding.CodingSubmission.Status.ACCEPTED)")
    long countSolvedByUserId(@Param("userId") Long userId);

    @Query("SELECT COUNT(c) FROM CodingSubmission c WHERE c.userId = :userId "
            + "AND (c.status = com.studentos.coding.CodingSubmission.Status.ATTEMPTED "
            + "OR c.status = com.studentos.coding.CodingSubmission.Status.WRONG_ANSWER "
            + "OR c.status = com.studentos.coding.CodingSubmission.Status.TIME_LIMIT "
            + "OR c.status = com.studentos.coding.CodingSubmission.Status.MEMORY_LIMIT "
            + "OR c.status = com.studentos.coding.CodingSubmission.Status.COMPILATION_ERROR "
            + "OR c.status = com.studentos.coding.CodingSubmission.Status.RUNTIME_ERROR "
            + "OR c.status = com.studentos.coding.CodingSubmission.Status.SYSTEM_ERROR)")
    long countAttemptedByUserId(@Param("userId") Long userId);

    Page<CodingSubmission> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    Page<CodingSubmission> findByUserIdAndProblemIdOrderByCreatedAtDesc(Long userId, Long problemId, Pageable pageable);

    List<CodingSubmission> findByUserIdAndProblemIdOrderByCreatedAtDesc(Long userId, Long problemId);

    @Query("SELECT COUNT(DISTINCT c.problemId) FROM CodingSubmission c "
            + "WHERE c.userId = :userId AND c.problemId IS NOT NULL")
    long countDistinctProblemsByUserId(@Param("userId") Long userId);

    Optional<CodingSubmission> findByUserIdAndId(Long userId, Long id);

    @Query("SELECT COUNT(c) FROM CodingSubmission c WHERE c.problemId = :problemId")
    long countByProblemId(@Param("problemId") Long problemId);

    @Query("SELECT COUNT(c) FROM CodingSubmission c WHERE c.problemId = :problemId "
            + "AND (c.status = com.studentos.coding.CodingSubmission.Status.SOLVED "
            + "OR c.status = com.studentos.coding.CodingSubmission.Status.ACCEPTED)")
    long countSolvedByProblemId(@Param("problemId") Long problemId);
}
