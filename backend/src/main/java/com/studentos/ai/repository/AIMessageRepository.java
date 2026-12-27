package com.studentos.ai.repository;

import com.studentos.ai.entity.AIMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AIMessageRepository extends JpaRepository<AIMessage, Long> {

    @Query("select m from AIMessage m, AIConversation c where c.id = m.conversationId and m.id = :messageId and c.userId = :userId")
    Optional<AIMessage> findByIdAndConversationUserId(@Param("messageId") Long messageId,
                                                       @Param("userId") Long userId);

    List<AIMessage> findByConversationIdOrderByCreatedAtAsc(Long conversationId);

    List<AIMessage> findByConversationIdAndRoleNotInOrderByCreatedAtAsc(Long conversationId,
                                                                         java.util.Collection<AIMessage.Role> roles);

    List<AIMessage> findTop20ByConversationIdAndRoleNotInOrderByCreatedAtDesc(Long conversationId,
                                                                              java.util.Collection<AIMessage.Role> roles);
}
