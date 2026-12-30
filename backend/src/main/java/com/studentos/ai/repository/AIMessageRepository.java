package com.studentos.ai.repository;

import com.studentos.ai.entity.AIMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface AIMessageRepository extends JpaRepository<AIMessage, Long> {

    List<AIMessage> findByConversationIdOrderByCreatedAtAsc(Long conversationId);

    List<AIMessage> findByConversationIdAndRoleNotInOrderByCreatedAtAsc(Long conversationId,
                                                                         java.util.Collection<AIMessage.Role> roles);

    List<AIMessage> findTop20ByConversationIdAndRoleNotInOrderByCreatedAtDesc(Long conversationId,
                                                                              java.util.Collection<AIMessage.Role> roles);

    @Query("""
            SELECT m FROM AIMessage m
            WHERE m.conversationId IN :conversationIds
              AND m.role <> :excludedRole
              AND NOT EXISTS (
                  SELECT newer.id FROM AIMessage newer
                  WHERE newer.conversationId = m.conversationId
                    AND newer.role <> :excludedRole
                    AND (newer.createdAt > m.createdAt
                         OR (newer.createdAt = m.createdAt AND newer.id > m.id))
              )
            """)
    List<AIMessage> findLatestMessagesByConversationIds(
            @Param("conversationIds") Collection<Long> conversationIds,
            @Param("excludedRole") AIMessage.Role excludedRole);
}
