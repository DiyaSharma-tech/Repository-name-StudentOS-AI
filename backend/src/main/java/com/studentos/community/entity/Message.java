package com.studentos.community.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;

@Entity
@Table(name = "messages",
        indexes = {@Index(name = "idx_messages_conversation", columnList = "conversation_id"), @Index(name = "idx_messages_sender", columnList = "sender_id"), @Index(name = "idx_messages_sent", columnList = "sent_at")})
public class Message {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "conversation_id", nullable = false) private Long conversationId;
    @Column(name = "sender_id", nullable = false) private Long senderId;
    @Column(columnDefinition = "text", nullable = false) private String content;
    @Column(name = "read_at") private LocalDateTime readAt;
    @CreationTimestamp @Column(name = "sent_at", updatable = false) private LocalDateTime sentAt;
    public Long getId() { return id; }
    public Long getConversationId() { return conversationId; }
    public void setConversationId(Long conversationId) { this.conversationId = conversationId; }
    public Long getSenderId() { return senderId; }
    public void setSenderId(Long senderId) { this.senderId = senderId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public LocalDateTime getReadAt() { return readAt; }
    public void setReadAt(LocalDateTime readAt) { this.readAt = readAt; }
    public LocalDateTime getSentAt() { return sentAt; }
}
