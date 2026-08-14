package com.studentos.ai.repository;

import com.studentos.ai.entity.AIFeedback;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AIFeedbackRepository extends JpaRepository<AIFeedback, Long> {
    Optional<AIFeedback> findByMessageIdAndUserId(Long messageId, Long userId);
    long countByRating(AIFeedback.Rating rating);
}
