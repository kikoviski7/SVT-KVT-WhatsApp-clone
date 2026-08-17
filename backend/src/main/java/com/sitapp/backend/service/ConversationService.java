package com.sitapp.backend.service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.sitapp.backend.dto.ConversationDto;
import com.sitapp.backend.dto.UserMapper;
import com.sitapp.backend.model.entity.Conversation;
import com.sitapp.backend.model.entity.ConversationParticipant;
import com.sitapp.backend.model.entity.GroupChat;
import com.sitapp.backend.model.entity.GroupMember;
import com.sitapp.backend.model.entity.Message;
import com.sitapp.backend.model.entity.User;
import com.sitapp.backend.model.enums.ConversationType;
import com.sitapp.backend.model.enums.GroupMemberRole;
import com.sitapp.backend.model.enums.MessageType;
import com.sitapp.backend.repository.ConversationParticipantRepository;
import com.sitapp.backend.repository.ConversationRepository;
import com.sitapp.backend.repository.GroupChatRepository;
import com.sitapp.backend.repository.GroupMemberRepository;
import com.sitapp.backend.repository.MessageDeliveryRepository;
import com.sitapp.backend.repository.MessageRepository;

@Service
public class ConversationService {

	private final ConversationRepository conversationRepository;
	private final ConversationParticipantRepository participantRepository;
	private final MessageRepository messageRepository;
	private final MessageDeliveryRepository messageDeliveryRepository;
	private final GroupChatRepository groupChatRepository;
	private final GroupMemberRepository groupMemberRepository;
	private final UserService userService;

	public ConversationService(
			ConversationRepository conversationRepository,
			ConversationParticipantRepository participantRepository,
			MessageRepository messageRepository,
			MessageDeliveryRepository messageDeliveryRepository,
			GroupChatRepository groupChatRepository,
			GroupMemberRepository groupMemberRepository,
			UserService userService) {
		this.conversationRepository = conversationRepository;
		this.participantRepository = participantRepository;
		this.messageRepository = messageRepository;
		this.messageDeliveryRepository = messageDeliveryRepository;
		this.groupChatRepository = groupChatRepository;
		this.groupMemberRepository = groupMemberRepository;
		this.userService = userService;
	}

	@Transactional(readOnly = true)
	public List<ConversationDto> listConversations(User currentUser, Instant activeFrom, Instant activeTo) {
		return participantRepository.findByUserIdOrderByConversationLastMessageAtDesc(currentUser.getId()).stream()
				.filter(participant -> matchesActivity(participant.getConversation().getLastMessageAt(), activeFrom, activeTo))
				.sorted(Comparator
						.comparing((ConversationParticipant p) -> p.getConversation().getLastMessageAt(),
								Comparator.nullsLast(Comparator.reverseOrder()))
						.thenComparing(p -> p.getConversation().getId(), Comparator.reverseOrder()))
				.map(participant -> toDto(participant.getConversation(), currentUser, participant))
				.toList();
	}

	private boolean matchesActivity(Instant lastMessageAt, Instant activeFrom, Instant activeTo) {
		if (activeFrom == null && activeTo == null) {
			return true;
		}
		if (lastMessageAt == null) {
			return false;
		}
		if (activeFrom != null && lastMessageAt.isBefore(activeFrom)) {
			return false;
		}
		if (activeTo != null && lastMessageAt.isAfter(activeTo)) {
			return false;
		}
		return true;
	}

	@Transactional
	public ConversationDto openOrGetDirectConversation(User currentUser, Long otherUserId) {
		if (currentUser.getId().equals(otherUserId)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot start a conversation with yourself");
		}

		User otherUser = userService.requireApprovedUser(otherUserId);

		Conversation conversation = conversationRepository
				.findDirectConversationBetween(currentUser.getId(), otherUser.getId())
				.orElseGet(() -> createDirectConversation(currentUser, otherUser));

		return toDto(conversation, currentUser);
	}

	@Transactional
	public ConversationDto getConversationForUser(User currentUser, Long conversationId) {
		Conversation conversation = conversationRepository.findById(conversationId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found"));

		ConversationParticipant participant = participantRepository
				.findByConversationIdAndUserId(conversationId, currentUser.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Not a conversation participant"));

		markConversationRead(participant);
		return toDto(conversation, currentUser, participant);
	}

	@Transactional(readOnly = true)
	public ConversationDto toDto(Conversation conversation, User currentUser) {
		ConversationParticipant currentParticipant = participantRepository
				.findByConversationIdAndUserId(conversation.getId(), currentUser.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Not a conversation participant"));
		return toDto(conversation, currentUser, currentParticipant);
	}

	private void markConversationRead(ConversationParticipant participant) {
		participant.setUnreadCount(0);
		participant.setLastReadAt(Instant.now());
		participantRepository.save(participant);
		messageDeliveryRepository.markReadForRecipientInConversation(
				participant.getUser().getId(),
				participant.getConversation().getId());
	}

	private Conversation createDirectConversation(User currentUser, User otherUser) {
		Conversation conversation = new Conversation();
		conversation.setType(ConversationType.DIRECT);
		conversation = conversationRepository.save(conversation);

		ConversationParticipant first = new ConversationParticipant();
		first.setConversation(conversation);
		first.setUser(currentUser);
		participantRepository.save(first);

		ConversationParticipant second = new ConversationParticipant();
		second.setConversation(conversation);
		second.setUser(otherUser);
		participantRepository.save(second);

		return conversation;
	}

	ConversationDto toDto(
			Conversation conversation,
			User currentUser,
			ConversationParticipant currentParticipant) {
		String preview = messageRepository.findFirstByConversationIdOrderBySentAtDesc(conversation.getId())
				.map(message -> {
					if (message.getType() == MessageType.VOICE) {
						return "Voice message";
					}
					if (message.getType() == MessageType.SYSTEM) {
						return message.getContent();
					}
					return message.getContent();
				})
				.orElse(null);

		if (conversation.getType() == ConversationType.GROUP) {
			GroupChat group = groupChatRepository.findByConversationId(conversation.getId())
					.orElse(null);
			boolean isAdmin = false;
			if (group != null) {
				isAdmin = groupMemberRepository.findByGroupChatIdAndUserId(group.getId(), currentUser.getId())
						.map(member -> member.getRole() == GroupMemberRole.ADMIN)
						.orElse(false);
			}
			return new ConversationDto(
					conversation.getId(),
					conversation.getType(),
					conversation.getLastMessageAt(),
					null,
					currentParticipant.getUnreadCount(),
					preview,
					group == null ? null : group.getId(),
					group == null ? "Group" : group.getName(),
					group == null ? null : group.getDescription(),
					group == null ? null : group.getImagePath(),
					isAdmin,
					group == null ? null : group.getInviteToken(),
					group != null && group.isInviteActive());
		}

		User other = participantRepository
				.findByConversationIdAndUserIdNot(conversation.getId(), currentUser.getId())
				.map(ConversationParticipant::getUser)
				.orElse(null);

		return new ConversationDto(
				conversation.getId(),
				conversation.getType(),
				conversation.getLastMessageAt(),
				other == null ? null : UserMapper.toSummary(other),
				currentParticipant.getUnreadCount(),
				preview,
				null,
				null,
				null,
				null,
				false,
				null,
				false);
	}
}
