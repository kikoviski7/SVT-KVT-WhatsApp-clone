package com.sitapp.backend.dto;

import java.util.List;

import com.sitapp.backend.model.entity.Message;
import com.sitapp.backend.model.enums.DeliveryStatus;

public final class MessageMapper {

	private MessageMapper() {
	}

	public static MessageDto toDto(
			Message message,
			DeliveryStatus deliveryStatus,
			List<ReactionCountDto> reactions,
			boolean starred) {
		return toDto(message, deliveryStatus, reactions, starred, null);
	}

	public static MessageDto toDto(
			Message message,
			DeliveryStatus deliveryStatus,
			List<ReactionCountDto> reactions,
			boolean starred,
			String voiceUrl) {
		Message replyTo = message.getReplyTo();
		Message forwardedFrom = message.getForwardedFrom();
		return new MessageDto(
				message.getId(),
				message.getConversation().getId(),
				message.getSender() == null ? null : message.getSender().getId(),
				message.getSender() == null ? null : message.getSender().getUsername(),
				message.getSender() == null ? null : message.getSender().getFirstName(),
				message.getSender() == null ? null : message.getSender().getLastName(),
				message.getType(),
				message.getContent(),
				message.getSentAt(),
				deliveryStatus,
				replyTo == null ? null : replyTo.getId(),
				replyTo == null ? null : replyTo.getContent(),
				replyTo == null || replyTo.getSender() == null
						? null
						: replyTo.getSender().getFirstName(),
				forwardedFrom != null,
				forwardedFrom == null ? null : forwardedFrom.getId(),
				reactions == null ? List.of() : reactions,
				starred,
				message.getVoiceMediaId(),
				message.getVoiceDurationMs(),
				message.getVoiceContentType(),
				voiceUrl);
	}
}
