package com.studentos.interview.repository;

import com.studentos.interview.entity.InterviewFeedback;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InterviewFeedbackRepository extends JpaRepository<InterviewFeedback, Long> {

    Optional<InterviewFeedback> findByAnswerId(Long answerId);

    List<InterviewFeedback> findByAnswerIdIn(List<Long> answerIds);
}
