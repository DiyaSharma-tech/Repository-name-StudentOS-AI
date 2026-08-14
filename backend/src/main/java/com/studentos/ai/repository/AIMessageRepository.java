package com.studentos.ai.repository;

import com.studentos.ai.entity.AIMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AIMessageRepository extends JpaRepository<AIMessage, Long> {

    List<AIMessage> findByConversationIdOrderByCreatedAtAsc(Long conversationId);

    List<AIMessage> findByConversationIdAndRoleNotInOrderByCreatedAtAsc(Long conversationId,
                                                                         java.util.Collection<AIMessage.Role> roles);

    List<AIMessage> findTop20ByConversationIdAndRoleNotInOrderByCreatedAtDesc(Long conversationId,
                                                                              java.util.Collection<AIMessage.Role> roles);
}
