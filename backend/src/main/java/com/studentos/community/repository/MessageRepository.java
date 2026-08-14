package com.studentos.community.repository;

import com.studentos.community.entity.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {
    Page<Message> findByConversationIdOrderBySentAtAsc(Long conversationId, Pageable pageable);
    Page<Message> findByConversationIdOrderBySentAtDesc(Long conversationId, Pageable pageable);
    Optional<Message> findTopByConversationIdOrderBySentAtDesc(Long conversationId);
    long countByConversationIdAndSenderIdNotAndReadAtIsNull(Long conversationId, Long senderId);
}
