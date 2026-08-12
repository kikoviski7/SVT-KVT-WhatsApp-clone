package com.sitapp.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sitapp.backend.model.entity.Message;

public interface MessageRepository extends JpaRepository<Message, Long> {

	List<Message> findByConversationIdOrderBySentAtAsc(Long conversationId);

	Optional<Message> findFirstByConversationIdOrderBySentAtDesc(Long conversationId);
}
