package com.sitapp.backend.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.sitapp.backend.model.entity.Message;
import com.sitapp.backend.model.enums.MessageType;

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

	long countBySentAtBetweenAndType(Instant from, Instant to, MessageType type);

	long countBySentAtBetween(Instant from, Instant to);

	@Query("""
			SELECT COUNT(DISTINCT m.sender.id) FROM Message m
			WHERE m.sender IS NOT NULL
			  AND m.sentAt >= :from AND m.sentAt <= :to
			""")
	long countDistinctSendersBetween(@Param("from") Instant from, @Param("to") Instant to);

	@Query("""
			SELECT m.sender.id, m.sender.username, m.sender.firstName, m.sender.lastName, COUNT(m)
			FROM Message m
			WHERE m.sender IS NOT NULL
			  AND m.sentAt >= :from AND m.sentAt <= :to
			GROUP BY m.sender.id, m.sender.username, m.sender.firstName, m.sender.lastName
			ORDER BY COUNT(m) DESC
			""")
	List<Object[]> findTopUsersByMessageCount(
			@Param("from") Instant from,
			@Param("to") Instant to,
			Pageable pageable);

	@Query("""
			SELECT gc.id, gc.name, COUNT(m)
			FROM Message m, GroupChat gc
			WHERE gc.conversation = m.conversation
			  AND m.sentAt >= :from AND m.sentAt <= :to
			GROUP BY gc.id, gc.name
			ORDER BY COUNT(m) DESC
			""")
	List<Object[]> findTopGroupsByMessageCount(
			@Param("from") Instant from,
			@Param("to") Instant to,
			Pageable pageable);

	@Query("""
			SELECT m.sentAt FROM Message m
			WHERE m.sentAt >= :from AND m.sentAt <= :to
			ORDER BY m.sentAt ASC
			""")
	List<Instant> findSentAtsBetween(@Param("from") Instant from, @Param("to") Instant to);

	@Query("""
			SELECT DISTINCT m.sender.id, m.sentAt FROM Message m
			WHERE m.sender IS NOT NULL
			  AND m.sentAt >= :from AND m.sentAt <= :to
			""")
	List<Object[]> findSenderActivityBetween(@Param("from") Instant from, @Param("to") Instant to);
}
