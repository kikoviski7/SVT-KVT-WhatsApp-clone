package com.sitapp.backend.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.sitapp.backend.dto.ConversationDto;
import com.sitapp.backend.dto.UserMapper;
import com.sitapp.backend.model.entity.Conversation;
import com.sitapp.backend.model.entity.ConversationParticipant;
import com.sitapp.backend.model.entity.User;
import com.sitapp.backend.model.enums.ConversationType;
import com.sitapp.backend.repository.ConversationParticipantRepository;
import com.sitapp.backend.repository.ConversationRepository;

@Service
public class ConversationService {

	private final ConversationRepository conversationRepository;
	private final ConversationParticipantRepository participantRepository;
	private final UserService userService;

	public ConversationService(
			ConversationRepository conversationRepository,
			ConversationParticipantRepository participantRepository,
			UserService userService) {
		this.conversationRepository = conversationRepository;
		this.participantRepository = participantRepository;
		this.userService = userService;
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

	@Transactional(readOnly = true)
	public ConversationDto getConversationForUser(User currentUser, Long conversationId) {
		Conversation conversation = conversationRepository.findById(conversationId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found"));

		participantRepository.findByConversationIdAndUserId(conversationId, currentUser.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Not a conversation participant"));

		return toDto(conversation, currentUser);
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

	private ConversationDto toDto(Conversation conversation, User currentUser) {
		ConversationParticipant currentParticipant = participantRepository
				.findByConversationIdAndUserId(conversation.getId(), currentUser.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Not a conversation participant"));

		User other = participantRepository
				.findByConversationIdAndUserIdNot(conversation.getId(), currentUser.getId())
				.map(ConversationParticipant::getUser)
				.orElse(null);

		return new ConversationDto(
				conversation.getId(),
				conversation.getType(),
				conversation.getLastMessageAt(),
				other == null ? null : UserMapper.toSummary(other),
				currentParticipant.getUnreadCount());
	}
}
