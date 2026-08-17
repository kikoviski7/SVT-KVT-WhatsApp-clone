package com.sitapp.backend.service;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import com.sitapp.backend.dto.MessageDto;

@Service
public class RealtimeEventPublisher {

	private final SimpMessagingTemplate messagingTemplate;

	public RealtimeEventPublisher(SimpMessagingTemplate messagingTemplate) {
		this.messagingTemplate = messagingTemplate;
	}

	public void publishMessage(MessageDto message) {
		if (message == null || message.conversationId() == null) {
			return;
		}
		messagingTemplate.convertAndSend("/topic/conversations." + message.conversationId(), message);
	}

	public void publishConversationUpdated(Long userId, Long conversationId) {
		if (userId == null || conversationId == null) {
			return;
		}
		messagingTemplate.convertAndSend(
				"/topic/users." + userId,
				new ConversationUpdatedEvent(conversationId));
	}

	public record ConversationUpdatedEvent(Long conversationId) {
	}
}
