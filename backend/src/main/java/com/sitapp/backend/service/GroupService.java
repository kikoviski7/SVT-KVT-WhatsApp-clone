package com.sitapp.backend.service;

import java.time.Instant;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.sitapp.backend.dto.AddGroupMemberRequest;
import com.sitapp.backend.dto.ConversationDto;
import com.sitapp.backend.dto.GroupDetailsDto;
import com.sitapp.backend.dto.GroupMemberDto;
import com.sitapp.backend.dto.InviteLinkDto;
import com.sitapp.backend.dto.MessageDto;
import com.sitapp.backend.dto.MessageMapper;
import com.sitapp.backend.dto.UpdateGroupMemberRoleRequest;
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
import com.sitapp.backend.repository.MessageRepository;

@Service
public class GroupService {

	private final ConversationRepository conversationRepository;
	private final ConversationParticipantRepository participantRepository;
	private final GroupChatRepository groupChatRepository;
	private final GroupMemberRepository groupMemberRepository;
	private final MessageRepository messageRepository;
	private final UserService userService;
	private final FileStorageService fileStorageService;
	private final ConversationService conversationService;
	private final RealtimeEventPublisher realtimeEventPublisher;

	public GroupService(
			ConversationRepository conversationRepository,
			ConversationParticipantRepository participantRepository,
			GroupChatRepository groupChatRepository,
			GroupMemberRepository groupMemberRepository,
			MessageRepository messageRepository,
			UserService userService,
			FileStorageService fileStorageService,
			ConversationService conversationService,
			RealtimeEventPublisher realtimeEventPublisher) {
		this.conversationRepository = conversationRepository;
		this.participantRepository = participantRepository;
		this.groupChatRepository = groupChatRepository;
		this.groupMemberRepository = groupMemberRepository;
		this.messageRepository = messageRepository;
		this.userService = userService;
		this.fileStorageService = fileStorageService;
		this.conversationService = conversationService;
		this.realtimeEventPublisher = realtimeEventPublisher;
	}

	@Transactional
	public ConversationDto createGroup(
			User creator,
			String name,
			String description,
			String memberIdsCsv,
			MultipartFile groupImage) {
		String trimmedName = requireName(name);
		Set<Long> memberIds = parseMemberIds(memberIdsCsv);
		memberIds.remove(creator.getId());

		Conversation conversation = new Conversation();
		conversation.setType(ConversationType.GROUP);
		conversation = conversationRepository.save(conversation);

		GroupChat group = new GroupChat();
		group.setConversation(conversation);
		group.setName(trimmedName);
		group.setDescription(blankToNull(description));
		group.setCreatedBy(creator);
		group.setImagePath(fileStorageService.storeGroupImage(groupImage));
		group = groupChatRepository.save(group);

		addMember(group, creator, GroupMemberRole.ADMIN);
		addParticipant(conversation, creator);

		for (Long memberId : memberIds) {
			User member = userService.requireApprovedUser(memberId);
			addMember(group, member, GroupMemberRole.MEMBER);
			addParticipant(conversation, member);
		}

		postSystemMessage(conversation, creator.getFirstName() + " created group \"" + trimmedName + "\"");
		return conversationService.toDto(conversation, creator);
	}

	@Transactional(readOnly = true)
	public GroupDetailsDto getGroup(User currentUser, Long groupId) {
		GroupChat group = requireGroup(groupId);
		requireMember(group, currentUser.getId());
		ConversationDto conversation = conversationService.toDto(group.getConversation(), currentUser);
		List<GroupMemberDto> members = groupMemberRepository.findByGroupChatId(groupId).stream()
				.map(this::toMemberDto)
				.toList();
		return new GroupDetailsDto(conversation, members);
	}

	@Transactional
	public ConversationDto updateGroup(
			User admin,
			Long groupId,
			String name,
			String description,
			MultipartFile groupImage) {
		GroupChat group = requireGroup(groupId);
		requireAdmin(group, admin.getId());

		if (name != null && !name.isBlank()) {
			String trimmed = name.trim();
			if (!trimmed.equals(group.getName())) {
				group.setName(trimmed);
				postSystemMessage(group.getConversation(),
						admin.getFirstName() + " changed the group name to \"" + trimmed + "\"");
			}
		}
		if (description != null) {
			String next = blankToNull(description);
			String prev = group.getDescription();
			if ((prev == null && next != null) || (prev != null && !prev.equals(next))) {
				group.setDescription(next);
				postSystemMessage(group.getConversation(),
						admin.getFirstName() + " updated the group description");
			}
		}
		String stored = fileStorageService.storeGroupImage(groupImage);
		if (stored != null) {
			group.setImagePath(stored);
			postSystemMessage(group.getConversation(),
					admin.getFirstName() + " changed the group photo");
		}

		groupChatRepository.save(group);
		return conversationService.toDto(group.getConversation(), admin);
	}

	@Transactional
	public GroupDetailsDto addMember(User admin, Long groupId, AddGroupMemberRequest request) {
		GroupChat group = requireGroup(groupId);
		requireAdmin(group, admin.getId());
		User member = userService.requireApprovedUser(request.userId());
		if (groupMemberRepository.existsByGroupChatIdAndUserId(groupId, member.getId())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "User is already a member");
		}
		addMember(group, member, GroupMemberRole.MEMBER);
		addParticipant(group.getConversation(), member);
		postSystemMessage(group.getConversation(),
				admin.getFirstName() + " added " + member.getFirstName());
		return getGroup(admin, groupId);
	}

	@Transactional
	public GroupDetailsDto removeMember(User admin, Long groupId, Long userId) {
		GroupChat group = requireGroup(groupId);
		requireAdmin(group, admin.getId());
		if (userId.equals(admin.getId())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot remove yourself with this action");
		}
		GroupMember member = groupMemberRepository.findByGroupChatIdAndUserId(groupId, userId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Member not found"));
		User removed = member.getUser();
		groupMemberRepository.delete(member);
		participantRepository.findByConversationIdAndUserId(group.getConversation().getId(), userId)
				.ifPresent(participantRepository::delete);
		postSystemMessage(group.getConversation(),
				admin.getFirstName() + " removed " + removed.getFirstName());
		return getGroup(admin, groupId);
	}

	@Transactional
	public GroupDetailsDto updateMemberRole(
			User admin,
			Long groupId,
			Long userId,
			UpdateGroupMemberRoleRequest request) {
		GroupChat group = requireGroup(groupId);
		requireAdmin(group, admin.getId());
		GroupMember member = groupMemberRepository.findByGroupChatIdAndUserId(groupId, userId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Member not found"));
		member.setRole(request.role());
		groupMemberRepository.save(member);
		String verb = request.role() == GroupMemberRole.ADMIN ? "made" : "removed admin role from";
		postSystemMessage(group.getConversation(),
				admin.getFirstName() + " " + verb + " " + member.getUser().getFirstName()
						+ (request.role() == GroupMemberRole.ADMIN ? " a group admin" : ""));
		return getGroup(admin, groupId);
	}

	@Transactional
	public InviteLinkDto generateInviteLink(User admin, Long groupId) {
		GroupChat group = requireGroup(groupId);
		requireAdmin(group, admin.getId());
		group.setInviteToken(UUID.randomUUID().toString().replace("-", ""));
		group.setInviteActive(true);
		groupChatRepository.save(group);
		return toInviteDto(group);
	}

	@Transactional
	public InviteLinkDto revokeInviteLink(User admin, Long groupId) {
		GroupChat group = requireGroup(groupId);
		requireAdmin(group, admin.getId());
		group.setInviteActive(false);
		group.setInviteToken(null);
		groupChatRepository.save(group);
		return toInviteDto(group);
	}

	@Transactional
	public ConversationDto joinByInvite(User user, String token) {
		GroupChat group = groupChatRepository.findByInviteToken(token)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invite link not found"));
		if (!group.isInviteActive()) {
			throw new ResponseStatusException(HttpStatus.GONE, "Invite link is no longer active");
		}
		if (!groupMemberRepository.existsByGroupChatIdAndUserId(group.getId(), user.getId())) {
			addMember(group, user, GroupMemberRole.MEMBER);
			addParticipant(group.getConversation(), user);
			postSystemMessage(group.getConversation(), user.getFirstName() + " joined via invite link");
		}
		return conversationService.toDto(group.getConversation(), user);
	}

	private void addMember(GroupChat group, User user, GroupMemberRole role) {
		GroupMember member = new GroupMember();
		member.setGroupChat(group);
		member.setUser(user);
		member.setRole(role);
		groupMemberRepository.save(member);
	}

	private void addParticipant(Conversation conversation, User user) {
		if (participantRepository.findByConversationIdAndUserId(conversation.getId(), user.getId()).isPresent()) {
			return;
		}
		ConversationParticipant participant = new ConversationParticipant();
		participant.setConversation(conversation);
		participant.setUser(user);
		participantRepository.save(participant);
	}

	private void postSystemMessage(Conversation conversation, String content) {
		Message message = new Message();
		message.setConversation(conversation);
		message.setSender(null);
		message.setType(MessageType.SYSTEM);
		message.setContent(content);
		message = messageRepository.save(message);
		conversation.setLastMessageAt(message.getSentAt() == null ? Instant.now() : message.getSentAt());
		conversationRepository.save(conversation);

		MessageDto dto = MessageMapper.toDto(message, null, List.of(), false, null);
		realtimeEventPublisher.publishMessage(dto);
		for (ConversationParticipant participant : participantRepository.findByConversationId(conversation.getId())) {
			realtimeEventPublisher.publishConversationUpdated(participant.getUser().getId(), conversation.getId());
		}
	}

	private GroupChat requireGroup(Long groupId) {
		return groupChatRepository.findById(groupId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Group not found"));
	}

	private GroupMember requireMember(GroupChat group, Long userId) {
		return groupMemberRepository.findByGroupChatIdAndUserId(group.getId(), userId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Not a group member"));
	}

	private void requireAdmin(GroupChat group, Long userId) {
		GroupMember member = requireMember(group, userId);
		if (member.getRole() != GroupMemberRole.ADMIN) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Group admin access required");
		}
	}

	private Set<Long> parseMemberIds(String memberIdsCsv) {
		Set<Long> ids = new HashSet<>();
		if (memberIdsCsv == null || memberIdsCsv.isBlank()) {
			return ids;
		}
		Arrays.stream(memberIdsCsv.split(","))
				.map(String::trim)
				.filter(s -> !s.isEmpty())
				.forEach(s -> {
					try {
						ids.add(Long.parseLong(s));
					} catch (NumberFormatException ex) {
						throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid member id: " + s);
					}
				});
		return ids;
	}

	private String requireName(String name) {
		if (name == null || name.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Group name is required");
		}
		return name.trim();
	}

	private String blankToNull(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return value.trim();
	}

	private GroupMemberDto toMemberDto(GroupMember member) {
		User user = member.getUser();
		return new GroupMemberDto(
				user.getId(),
				user.getUsername(),
				user.getFirstName(),
				user.getLastName(),
				user.getProfileImagePath(),
				member.getRole());
	}

	private InviteLinkDto toInviteDto(GroupChat group) {
		String token = group.getInviteToken();
		return new InviteLinkDto(
				token,
				group.isInviteActive(),
				token == null ? null : "/join/" + token);
	}
}
