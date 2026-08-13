package com.sitapp.backend.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sitapp.backend.model.entity.MessageReaction;

public interface MessageReactionRepository extends JpaRepository<MessageReaction, Long> {

	List<MessageReaction> findByMessageId(Long messageId);

	List<MessageReaction> findByMessageIdIn(Collection<Long> messageIds);

	Optional<MessageReaction> findByMessageIdAndUserId(Long messageId, Long userId);
}
