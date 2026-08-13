package com.sitapp.backend.dto;

import java.time.Instant;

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
		DeliveryStatus deliveryStatus) {
}
