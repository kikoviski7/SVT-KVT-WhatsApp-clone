package com.sitapp.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sitapp.backend.model.entity.Conversation;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {
}
