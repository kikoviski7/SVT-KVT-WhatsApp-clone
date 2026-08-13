package com.sitapp.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.sitapp.backend.model.entity.Message;

public interface MessageRepository extends JpaRepository<Message, Long> {

	List<Message> findByConversationIdOrderBySentAtAsc(Long conversationId);

	Optional<Message> findFirstByConversationIdOrderBySentAtDesc(Long conversationId);

	@Query("""
			SELECT m FROM Message m
			LEFT JOIN FETCH m.sender
			LEFT JOIN FETCH m.replyTo rt
			LEFT JOIN FETCH rt.sender
			LEFT JOIN FETCH m.forwardedFrom
			WHERE m.conversation.id = :conversationId
			  AND (
			        :query IS NULL OR :query = ''
			     OR LOWER(m.content) LIKE LOWER(CONCAT('%', :query, '%'))
			  )
			ORDER BY m.sentAt ASC
			""")
	List<Message> findByConversationIdFiltered(
			@Param("conversationId") Long conversationId,
			@Param("query") String query);
}
