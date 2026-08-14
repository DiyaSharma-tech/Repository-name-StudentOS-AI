package com.studentos.interview.repository;

import com.studentos.interview.entity.InterviewAnswer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InterviewAnswerRepository extends JpaRepository<InterviewAnswer, Long> {

    Optional<InterviewAnswer> findByQuestionId(Long questionId);

    List<InterviewAnswer> findByQuestionIdIn(List<Long> questionIds);
}
