package com.sitapp.backend.service;

import java.time.Instant;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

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

	@Transactional
	public List<MessageDto> listMessages(User currentUser, Long conversationId) {
		requireParticipant(conversationId, currentUser.getId());

		// Opening/loading the chat delivers messages to this recipient.
		messageDeliveryRepository.markDeliveredForRecipientInConversation(currentUser.getId(), conversationId);

		List<Message> messages = messageRepository.findByConversationIdOrderBySentAtAsc(conversationId);
		Map<Long, DeliveryStatus> statusByMessageId = resolveDeliveryStatuses(messages);
		return messages.stream()
				.map(message -> {
					DeliveryStatus status = null;
					if (message.getSender() != null && message.getSender().getId().equals(currentUser.getId())) {
						status = statusByMessageId.getOrDefault(message.getId(), DeliveryStatus.SENT);
					}
					return MessageMapper.toDto(message, status);
				})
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

		return MessageMapper.toDto(message, DeliveryStatus.SENT);
	}

	private Map<Long, DeliveryStatus> resolveDeliveryStatuses(List<Message> messages) {
		List<Long> messageIds = messages.stream().map(Message::getId).toList();
		if (messageIds.isEmpty()) {
			return Map.of();
		}

		Map<Long, Set<DeliveryStatus>> statuses = new HashMap<>();
		for (MessageDelivery delivery : messageDeliveryRepository.findByMessageIdIn(messageIds)) {
			statuses
					.computeIfAbsent(delivery.getMessage().getId(), id -> EnumSet.noneOf(DeliveryStatus.class))
					.add(delivery.getStatus());
		}

		Map<Long, DeliveryStatus> result = new HashMap<>();
		for (Map.Entry<Long, Set<DeliveryStatus>> entry : statuses.entrySet()) {
			result.put(entry.getKey(), aggregateStatus(entry.getValue()));
		}
		return result;
	}

	private DeliveryStatus aggregateStatus(Set<DeliveryStatus> statuses) {
		if (statuses.isEmpty()) {
			return DeliveryStatus.SENT;
		}
		if (statuses.stream().allMatch(status -> status == DeliveryStatus.READ)) {
			return DeliveryStatus.READ;
		}
		if (statuses.stream().allMatch(status -> status == DeliveryStatus.DELIVERED || status == DeliveryStatus.READ)) {
			return DeliveryStatus.DELIVERED;
		}
		return DeliveryStatus.SENT;
	}

	private ConversationParticipant requireParticipant(Long conversationId, Long userId) {
		return participantRepository.findByConversationIdAndUserId(conversationId, userId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Not a conversation participant"));
	}
}
