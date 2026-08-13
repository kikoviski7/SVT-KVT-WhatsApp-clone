package com.sitapp.backend.dto;

import com.sitapp.backend.model.entity.Message;
import com.sitapp.backend.model.enums.DeliveryStatus;

public final class MessageMapper {

	private MessageMapper() {
	}

	public static MessageDto toDto(Message message, DeliveryStatus deliveryStatus) {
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
				deliveryStatus);
	}
}
