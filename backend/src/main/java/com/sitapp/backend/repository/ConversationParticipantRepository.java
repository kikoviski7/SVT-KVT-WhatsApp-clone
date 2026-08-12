package com.sitapp.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sitapp.backend.model.entity.ConversationParticipant;

public interface ConversationParticipantRepository extends JpaRepository<ConversationParticipant, Long> {

	List<ConversationParticipant> findByUserIdOrderByConversationLastMessageAtDesc(Long userId);

	List<ConversationParticipant> findByConversationId(Long conversationId);

	Optional<ConversationParticipant> findByConversationIdAndUserId(Long conversationId, Long userId);

	Optional<ConversationParticipant> findByConversationIdAndUserIdNot(Long conversationId, Long userId);
}
