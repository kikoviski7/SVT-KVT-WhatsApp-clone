package com.sitapp.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sitapp.backend.model.entity.StarredMessage;

public interface StarredMessageRepository extends JpaRepository<StarredMessage, Long> {

	List<StarredMessage> findByUserIdOrderByStarredAtDesc(Long userId);

	Optional<StarredMessage> findByUserIdAndMessageId(Long userId, Long messageId);

	boolean existsByUserIdAndMessageId(Long userId, Long messageId);
}
