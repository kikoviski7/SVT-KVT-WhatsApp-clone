package com.sitapp.backend.dto;

import java.time.Instant;
import java.util.List;

import com.sitapp.backend.model.enums.DeliveryStatus;
import com.sitapp.backend.model.enums.MessageType;

public record MessageDto(
		Long id,
		Long conversationId,
		Long senderId,
		String senderUsername,
		String senderFirstName,
		String senderLastName,
		MessageType type,
		String content,
		Instant sentAt,
		DeliveryStatus deliveryStatus,
		Long replyToMessageId,
		String replyToContent,
		String replyToSenderName,
		boolean forwarded,
		Long forwardedFromMessageId,
		List<ReactionCountDto> reactions,
		boolean starred,
		String voiceMediaId,
		Integer voiceDurationMs,
		String voiceContentType,
		String voiceUrl) {
}
