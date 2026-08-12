package com.sitapp.backend.dto;

import java.time.Instant;

import com.sitapp.backend.model.enums.ConversationType;

public record ConversationDto(
		Long id,
		ConversationType type,
		Instant lastMessageAt,
		UserSummaryDto otherParticipant,
		int unreadCount,
		String lastMessagePreview) {
}
