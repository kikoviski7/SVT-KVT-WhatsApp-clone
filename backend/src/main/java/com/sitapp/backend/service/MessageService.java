package com.sitapp.backend.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.sitapp.backend.dto.ForwardMessageRequest;
import com.sitapp.backend.dto.MessageDto;
import com.sitapp.backend.dto.MessageMapper;
import com.sitapp.backend.dto.ReactToMessageRequest;
import com.sitapp.backend.dto.ReactionCountDto;
import com.sitapp.backend.dto.SendMessageRequest;
import com.sitapp.backend.dto.StarredMessageDto;
import com.sitapp.backend.model.entity.Conversation;
import com.sitapp.backend.model.entity.ConversationParticipant;
import com.sitapp.backend.model.entity.Message;
import com.sitapp.backend.model.entity.MessageDelivery;
import com.sitapp.backend.model.entity.MessageReaction;
import com.sitapp.backend.model.entity.StarredMessage;
import com.sitapp.backend.model.entity.User;
import com.sitapp.backend.model.enums.DeliveryStatus;
import com.sitapp.backend.model.enums.MessageType;
import com.sitapp.backend.repository.ConversationParticipantRepository;
import com.sitapp.backend.repository.ConversationRepository;
import com.sitapp.backend.repository.MessageDeliveryRepository;
import com.sitapp.backend.repository.MessageReactionRepository;
import com.sitapp.backend.repository.MessageRepository;
import com.sitapp.backend.repository.StarredMessageRepository;

@Service
public class MessageService {

	private static final Set<String> ALLOWED_EMOJIS = Set.of("👍", "❤️", "😂", "😮", "😢", "🙏");

	private final MessageRepository messageRepository;
	private final ConversationRepository conversationRepository;
	private final ConversationParticipantRepository participantRepository;
	private final MessageDeliveryRepository messageDeliveryRepository;
	private final MessageReactionRepository messageReactionRepository;
	private final StarredMessageRepository starredMessageRepository;
	private final MediaServiceClient mediaServiceClient;
	private final RealtimeEventPublisher realtimeEventPublisher;

	public MessageService(
			MessageRepository messageRepository,
			ConversationRepository conversationRepository,
			ConversationParticipantRepository participantRepository,
			MessageDeliveryRepository messageDeliveryRepository,
			MessageReactionRepository messageReactionRepository,
			StarredMessageRepository starredMessageRepository,
			MediaServiceClient mediaServiceClient,
			RealtimeEventPublisher realtimeEventPublisher) {
		this.messageRepository = messageRepository;
		this.conversationRepository = conversationRepository;
		this.participantRepository = participantRepository;
		this.messageDeliveryRepository = messageDeliveryRepository;
		this.messageReactionRepository = messageReactionRepository;
		this.starredMessageRepository = starredMessageRepository;
		this.mediaServiceClient = mediaServiceClient;
		this.realtimeEventPublisher = realtimeEventPublisher;
	}

	@Transactional
	public List<MessageDto> listMessages(User currentUser, Long conversationId, String query) {
		requireParticipant(conversationId, currentUser.getId());

		messageDeliveryRepository.markDeliveredForRecipientInConversation(currentUser.getId(), conversationId);

		String trimmed = query == null ? "" : query.trim();
		List<Message> messages = messageRepository.findByConversationIdFiltered(conversationId, trimmed);
		return toDtos(messages, currentUser.getId());
	}

	@Transactional(readOnly = true)
	public List<StarredMessageDto> listStarredMessages(User currentUser) {
		List<StarredMessage> starred = starredMessageRepository.findDetailedByUserId(currentUser.getId());
		List<Message> messages = starred.stream().map(StarredMessage::getMessage).toList();
		Map<Long, MessageDto> dtoById = toDtos(messages, currentUser.getId()).stream()
				.collect(Collectors.toMap(MessageDto::id, dto -> dto, (a, b) -> a, LinkedHashMap::new));

		List<StarredMessageDto> result = new ArrayList<>();
		for (StarredMessage item : starred) {
			MessageDto dto = dtoById.get(item.getMessage().getId());
			if (dto != null) {
				result.add(new StarredMessageDto(item.getId(), item.getStarredAt(), dto));
			}
		}
		return result;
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

		if (request.replyToMessageId() != null) {
			Message replyTo = requireMessageInConversation(request.replyToMessageId(), conversationId);
			message.setReplyTo(replyTo);
		}

		message = messageRepository.save(message);
		notifyParticipants(conversation, message, currentUser.getId());
		MessageDto dto = toDtos(List.of(message), currentUser.getId()).getFirst();
		broadcast(dto, conversation.getId());
		return dto;
	}

	@Transactional
	public MessageDto sendVoiceMessage(
			User currentUser,
			Long conversationId,
			MultipartFile file,
			Integer durationMs) {
		ConversationParticipant senderParticipant = requireParticipant(conversationId, currentUser.getId());
		Conversation conversation = senderParticipant.getConversation();

		MediaServiceClient.VoiceStored stored = mediaServiceClient.uploadVoice(file);

		Message message = new Message();
		message.setConversation(conversation);
		message.setSender(currentUser);
		message.setType(MessageType.VOICE);
		message.setContent(null);
		message.setVoiceMediaId(stored.id());
		message.setVoiceContentType(stored.contentType());
		message.setVoiceDurationMs(durationMs == null || durationMs < 0 ? null : durationMs);

		message = messageRepository.save(message);
		notifyParticipants(conversation, message, currentUser.getId());
		MessageDto dto = toDtos(List.of(message), currentUser.getId()).getFirst();
		broadcast(dto, conversation.getId());
		return dto;
	}

	@Transactional
	public MessageDto forwardMessage(
			User currentUser,
			Long sourceConversationId,
			Long messageId,
			ForwardMessageRequest request) {
		requireParticipant(sourceConversationId, currentUser.getId());
		Message source = requireMessageInConversation(messageId, sourceConversationId);

		ConversationParticipant targetParticipant =
				requireParticipant(request.targetConversationId(), currentUser.getId());
		Conversation target = targetParticipant.getConversation();

		Message forwarded = new Message();
		forwarded.setConversation(target);
		forwarded.setSender(currentUser);
		forwarded.setType(source.getType() == null ? MessageType.TEXT : source.getType());
		forwarded.setContent(source.getContent());
		forwarded.setVoiceMediaId(source.getVoiceMediaId());
		forwarded.setVoiceContentType(source.getVoiceContentType());
		forwarded.setVoiceDurationMs(source.getVoiceDurationMs());
		forwarded.setForwardedFrom(source);
		forwarded = messageRepository.save(forwarded);

		notifyParticipants(target, forwarded, currentUser.getId());
		MessageDto dto = toDtos(List.of(forwarded), currentUser.getId()).getFirst();
		broadcast(dto, target.getId());
		return dto;
	}

	@Transactional
	public MessageDto starMessage(User currentUser, Long conversationId, Long messageId) {
		requireParticipant(conversationId, currentUser.getId());
		Message message = requireMessageInConversation(messageId, conversationId);

		if (!starredMessageRepository.existsByUserIdAndMessageId(currentUser.getId(), messageId)) {
			StarredMessage starred = new StarredMessage();
			starred.setUser(currentUser);
			starred.setMessage(message);
			starredMessageRepository.save(starred);
		}

		return toDtos(List.of(message), currentUser.getId()).getFirst();
	}

	@Transactional
	public MessageDto unstarMessage(User currentUser, Long conversationId, Long messageId) {
		requireParticipant(conversationId, currentUser.getId());
		requireMessageInConversation(messageId, conversationId);

		starredMessageRepository.findByUserIdAndMessageId(currentUser.getId(), messageId)
				.ifPresent(starredMessageRepository::delete);

		Message message = messageRepository.findById(messageId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found"));
		return toDtos(List.of(message), currentUser.getId()).getFirst();
	}

	@Transactional
	public MessageDto reactToMessage(
			User currentUser,
			Long conversationId,
			Long messageId,
			ReactToMessageRequest request) {
		requireParticipant(conversationId, currentUser.getId());
		Message message = requireMessageInConversation(messageId, conversationId);

		String emoji = request.emoji().trim();
		if (!ALLOWED_EMOJIS.contains(emoji)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported emoji reaction");
		}

		MessageReaction reaction = messageReactionRepository
				.findByMessageIdAndUserId(messageId, currentUser.getId())
				.orElseGet(MessageReaction::new);
		reaction.setMessage(message);
		reaction.setUser(currentUser);
		reaction.setEmoji(emoji);
		messageReactionRepository.save(reaction);

		return toDtos(List.of(message), currentUser.getId()).getFirst();
	}

	@Transactional
	public MessageDto removeReaction(User currentUser, Long conversationId, Long messageId) {
		requireParticipant(conversationId, currentUser.getId());
		requireMessageInConversation(messageId, conversationId);

		messageReactionRepository.findByMessageIdAndUserId(messageId, currentUser.getId())
				.ifPresent(messageReactionRepository::delete);

		Message message = messageRepository.findById(messageId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found"));
		return toDtos(List.of(message), currentUser.getId()).getFirst();
	}

	private void broadcast(MessageDto dto, Long conversationId) {
		realtimeEventPublisher.publishMessage(dto);
		for (ConversationParticipant participant : participantRepository.findByConversationId(conversationId)) {
			realtimeEventPublisher.publishConversationUpdated(participant.getUser().getId(), conversationId);
		}
	}

	private void notifyParticipants(Conversation conversation, Message message, Long senderId) {
		Instant sentAt = message.getSentAt();
		conversation.setLastMessageAt(sentAt);
		conversationRepository.save(conversation);

		List<ConversationParticipant> participants = participantRepository.findByConversationId(conversation.getId());
		for (ConversationParticipant participant : participants) {
			if (participant.getUser().getId().equals(senderId)) {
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
	}

	private List<MessageDto> toDtos(List<Message> messages, Long currentUserId) {
		Map<Long, DeliveryStatus> statusByMessageId = resolveDeliveryStatuses(messages);
		Map<Long, List<ReactionCountDto>> reactionsByMessageId = resolveReactions(messages, currentUserId);
		Set<Long> starredIds = resolveStarredIds(messages, currentUserId);

		return messages.stream()
				.map(message -> {
					DeliveryStatus status = null;
					if (message.getSender() != null && message.getSender().getId().equals(currentUserId)) {
						status = statusByMessageId.getOrDefault(message.getId(), DeliveryStatus.SENT);
					}
					String voiceUrl = message.getVoiceMediaId() == null
							? null
							: mediaServiceClient.voiceUrl(message.getVoiceMediaId());
					return MessageMapper.toDto(
							message,
							status,
							reactionsByMessageId.getOrDefault(message.getId(), List.of()),
							starredIds.contains(message.getId()),
							voiceUrl);
				})
				.toList();
	}

	private Set<Long> resolveStarredIds(List<Message> messages, Long currentUserId) {
		List<Long> messageIds = messages.stream().map(Message::getId).toList();
		if (messageIds.isEmpty()) {
			return Set.of();
		}
		return starredMessageRepository.findByUserIdAndMessageIdIn(currentUserId, messageIds).stream()
				.map(starred -> starred.getMessage().getId())
				.collect(Collectors.toCollection(HashSet::new));
	}

	private Map<Long, List<ReactionCountDto>> resolveReactions(List<Message> messages, Long currentUserId) {
		List<Long> messageIds = messages.stream().map(Message::getId).toList();
		if (messageIds.isEmpty()) {
			return Map.of();
		}

		Map<Long, Map<String, ReactionAccumulator>> byMessage = new HashMap<>();
		for (MessageReaction reaction : messageReactionRepository.findByMessageIdIn(messageIds)) {
			Long messageId = reaction.getMessage().getId();
			Map<String, ReactionAccumulator> byEmoji =
					byMessage.computeIfAbsent(messageId, id -> new LinkedHashMap<>());
			ReactionAccumulator acc = byEmoji.computeIfAbsent(reaction.getEmoji(), emoji -> new ReactionAccumulator());
			acc.count++;
			if (reaction.getUser().getId().equals(currentUserId)) {
				acc.reactedByMe = true;
			}
		}

		Map<Long, List<ReactionCountDto>> result = new HashMap<>();
		for (Map.Entry<Long, Map<String, ReactionAccumulator>> entry : byMessage.entrySet()) {
			List<ReactionCountDto> counts = new ArrayList<>();
			for (Map.Entry<String, ReactionAccumulator> emojiEntry : entry.getValue().entrySet()) {
				counts.add(new ReactionCountDto(
						emojiEntry.getKey(),
						emojiEntry.getValue().count,
						emojiEntry.getValue().reactedByMe));
			}
			result.put(entry.getKey(), counts);
		}
		return result;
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

	private Message requireMessageInConversation(Long messageId, Long conversationId) {
		Message message = messageRepository.findById(messageId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found"));
		if (!message.getConversation().getId().equals(conversationId)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message does not belong to this conversation");
		}
		return message;
	}

	private ConversationParticipant requireParticipant(Long conversationId, Long userId) {
		return participantRepository.findByConversationIdAndUserId(conversationId, userId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Not a conversation participant"));
	}

	private static final class ReactionAccumulator {
		private int count;
		private boolean reactedByMe;
	}
}
