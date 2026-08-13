package com.sitapp.backend.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.sitapp.backend.model.entity.StarredMessage;

public interface StarredMessageRepository extends JpaRepository<StarredMessage, Long> {

	List<StarredMessage> findByUserIdOrderByStarredAtDesc(Long userId);

	@Query("""
			SELECT sm FROM StarredMessage sm
			JOIN FETCH sm.message m
			JOIN FETCH m.conversation
			LEFT JOIN FETCH m.sender
			LEFT JOIN FETCH m.replyTo rt
			LEFT JOIN FETCH rt.sender
			LEFT JOIN FETCH m.forwardedFrom
			WHERE sm.user.id = :userId
			ORDER BY sm.starredAt DESC
			""")
	List<StarredMessage> findDetailedByUserId(@Param("userId") Long userId);

	Optional<StarredMessage> findByUserIdAndMessageId(Long userId, Long messageId);

	boolean existsByUserIdAndMessageId(Long userId, Long messageId);

	List<StarredMessage> findByUserIdAndMessageIdIn(Long userId, Collection<Long> messageIds);
}
