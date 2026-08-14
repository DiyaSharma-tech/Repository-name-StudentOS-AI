package com.studentos.community.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "conversation_members",
        indexes = {@Index(name = "idx_conversation_members_conversation", columnList = "conversation_id"), @Index(name = "idx_conversation_members_user", columnList = "user_id")},
        uniqueConstraints = @UniqueConstraint(name = "uk_conversation_members_conversation_user", columnNames = {"conversation_id", "user_id"}))
public class ConversationMember {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "conversation_id", nullable = false) private Long conversationId;
    @Column(name = "user_id", nullable = false) private Long userId;

    public ConversationMember() {}

    public ConversationMember(Long conversationId, Long userId) {
        this.conversationId = conversationId;
        this.userId = userId;
    }

    public Long getId() { return id; }
    public Long getConversationId() { return conversationId; }
    public void setConversationId(Long conversationId) { this.conversationId = conversationId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
}
