package com.sitapp.backend.repository;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sitapp.backend.model.entity.GroupChat;

public interface GroupChatRepository extends JpaRepository<GroupChat, Long> {

	Optional<GroupChat> findByConversationId(Long conversationId);

	Optional<GroupChat> findByInviteToken(String inviteToken);

	long countByCreatedAtBetween(Instant from, Instant to);
}
