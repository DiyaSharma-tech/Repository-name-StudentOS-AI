package com.studentos.ai.repository;

import com.studentos.ai.entity.AIConversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AIConversationRepository extends JpaRepository<AIConversation, Long> {

    List<AIConversation> findByUserIdOrderByUpdatedAtDesc(Long userId);

    List<AIConversation> findByUserIdAndStatusOrderByUpdatedAtDesc(Long userId, AIConversation.Status status);

    Optional<AIConversation> findByIdAndUserId(Long id, Long userId);

    long countByUserId(Long userId);
}
