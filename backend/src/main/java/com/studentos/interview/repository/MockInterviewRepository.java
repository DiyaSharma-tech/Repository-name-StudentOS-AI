package com.studentos.interview.repository;

import com.studentos.interview.entity.MockInterview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface MockInterviewRepository extends JpaRepository<MockInterview, Long> {

    Optional<MockInterview> findByIdAndUserId(Long id, Long userId);

    List<MockInterview> findByUserIdOrderByCreatedAtDesc(Long userId);

    long countByUserIdAndCreatedAtAfter(Long userId, LocalDateTime after);

    @Query("SELECT COUNT(m) FROM MockInterview m WHERE m.userId = :userId AND m.status = 'COMPLETED'")
    long countCompletedByUserId(@Param("userId") Long userId);
}
