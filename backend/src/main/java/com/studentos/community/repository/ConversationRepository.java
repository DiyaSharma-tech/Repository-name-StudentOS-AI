package com.studentos.community.repository;
import com.studentos.community.entity.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ConversationRepository extends JpaRepository<Conversation, Long> {}
