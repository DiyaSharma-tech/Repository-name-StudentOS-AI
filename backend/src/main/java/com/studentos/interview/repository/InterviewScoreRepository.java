package com.studentos.interview.repository;

import com.studentos.interview.entity.InterviewScore;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InterviewScoreRepository extends JpaRepository<InterviewScore, Long> {

    Optional<InterviewScore> findByInterviewId(Long interviewId);

    List<InterviewScore> findByUserIdOrderByCompletedAtDesc(Long userId);

    List<InterviewScore> findTop10ByUserIdOrderByCompletedAtDesc(Long userId);

    Optional<InterviewScore> findFirstByUserIdOrderByCompletedAtDesc(Long userId);

    List<InterviewScore> findFirst2ByUserIdOrderByCompletedAtDesc(Long userId);
}
