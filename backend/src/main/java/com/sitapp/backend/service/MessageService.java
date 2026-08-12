package com.sitapp.backend.service;

import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.sitapp.backend.dto.MessageDto;
import com.sitapp.backend.dto.MessageMapper;
import com.sitapp.backend.dto.SendMessageRequest;
import com.sitapp.backend.model.entity.Conversation;
import com.sitapp.backend.model.entity.ConversationParticipant;
import com.sitapp.backend.model.entity.Message;
import com.sitapp.backend.model.entity.MessageDelivery;
import com.sitapp.backend.model.entity.User;
import com.sitapp.backend.model.enums.DeliveryStatus;
import com.sitapp.backend.model.enums.MessageType;
import com.sitapp.backend.repository.ConversationParticipantRepository;
import com.sitapp.backend.repository.ConversationRepository;
import com.sitapp.backend.repository.MessageDeliveryRepository;
import com.sitapp.backend.repository.MessageRepository;

@Service
public class MessageService {

	private final MessageRepository messageRepository;
	private final ConversationRepository conversationRepository;
	private final ConversationParticipantRepository participantRepository;
	private final MessageDeliveryRepository messageDeliveryRepository;

	public MessageService(
			MessageRepository messageRepository,
			ConversationRepository conversationRepository,
			ConversationParticipantRepository participantRepository,
			MessageDeliveryRepository messageDeliveryRepository) {
		this.messageRepository = messageRepository;
		this.conversationRepository = conversationRepository;
		this.participantRepository = participantRepository;
		this.messageDeliveryRepository = messageDeliveryRepository;
	}

	@Transactional(readOnly = true)
	public List<MessageDto> listMessages(User currentUser, Long conversationId) {
		requireParticipant(conversationId, currentUser.getId());
		return messageRepository.findByConversationIdOrderBySentAtAsc(conversationId).stream()
				.map(MessageMapper::toDto)
				.toList();
	}

	@Transactional
	public MessageDto sendTextMessage(User currentUser, Long conversationId, SendMessageRequest request) {
		ConversationParticipant senderParticipant = requireParticipant(conversationId, currentUser.getId());
		Conversation conversation = senderParticipant.getConversation();

		Message message = new Message();
		message.setConversation(conversation);
		message.setSender(currentUser);
		message.setType(MessageType.TEXT);
		message.setContent(request.content().trim());
		message = messageRepository.save(message);

		Instant sentAt = message.getSentAt();
		conversation.setLastMessageAt(sentAt);
		conversationRepository.save(conversation);

		List<ConversationParticipant> participants = participantRepository.findByConversationId(conversationId);
		for (ConversationParticipant participant : participants) {
			if (participant.getUser().getId().equals(currentUser.getId())) {
				continue;
			}

			participant.setUnreadCount(participant.getUnreadCount() + 1);
			participantRepository.save(participant);

			MessageDelivery delivery = new MessageDelivery();
			delivery.setMessage(message);
			delivery.setRecipient(participant.getUser());
			delivery.setStatus(DeliveryStatus.SENT);
			messageDeliveryRepository.save(delivery);
		}

		return MessageMapper.toDto(message);
	}

	private ConversationParticipant requireParticipant(Long conversationId, Long userId) {
		return participantRepository.findByConversationIdAndUserId(conversationId, userId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Not a conversation participant"));
	}
}
