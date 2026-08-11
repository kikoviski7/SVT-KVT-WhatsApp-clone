package com.sitapp.backend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.sitapp.backend.model.entity.Conversation;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {

	@Query("""
			SELECT c FROM Conversation c
			JOIN ConversationParticipant p1 ON p1.conversation = c
			JOIN ConversationParticipant p2 ON p2.conversation = c
			WHERE c.type = com.sitapp.backend.model.enums.ConversationType.DIRECT
			  AND p1.user.id = :userId1
			  AND p2.user.id = :userId2
			""")
	Optional<Conversation> findDirectConversationBetween(
			@Param("userId1") Long userId1,
			@Param("userId2") Long userId2);
}
