package com.sitapp.backend.controller;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.sitapp.backend.dto.AddGroupMemberRequest;
import com.sitapp.backend.dto.ConversationDto;
import com.sitapp.backend.dto.GroupDetailsDto;
import com.sitapp.backend.dto.InviteLinkDto;
import com.sitapp.backend.dto.UpdateGroupMemberRoleRequest;
import com.sitapp.backend.model.entity.User;
import com.sitapp.backend.security.CurrentUserResolver;
import com.sitapp.backend.service.GroupService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/groups")
public class GroupController {

	private final GroupService groupService;
	private final CurrentUserResolver currentUserResolver;

	public GroupController(GroupService groupService, CurrentUserResolver currentUserResolver) {
		this.groupService = groupService;
		this.currentUserResolver = currentUserResolver;
	}

	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ConversationDto createGroup(
			@RequestParam String name,
			@RequestParam(required = false) String description,
			@RequestParam(required = false) String memberIds,
			@RequestPart(value = "groupImage", required = false) MultipartFile groupImage) {
		User currentUser = currentUserResolver.requireCurrentUser();
		return groupService.createGroup(currentUser, name, description, memberIds, groupImage);
	}

	@GetMapping("/{groupId}")
	public GroupDetailsDto getGroup(@PathVariable Long groupId) {
		User currentUser = currentUserResolver.requireCurrentUser();
		return groupService.getGroup(currentUser, groupId);
	}

	@PutMapping(path = "/{groupId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ConversationDto updateGroup(
			@PathVariable Long groupId,
			@RequestParam(required = false) String name,
			@RequestParam(required = false) String description,
			@RequestPart(value = "groupImage", required = false) MultipartFile groupImage) {
		User currentUser = currentUserResolver.requireCurrentUser();
		return groupService.updateGroup(currentUser, groupId, name, description, groupImage);
	}

	@PostMapping("/{groupId}/members")
	public GroupDetailsDto addMember(
			@PathVariable Long groupId,
			@Valid @RequestBody AddGroupMemberRequest request) {
		User currentUser = currentUserResolver.requireCurrentUser();
		return groupService.addMember(currentUser, groupId, request);
	}

	@DeleteMapping("/{groupId}/members/{userId}")
	public GroupDetailsDto removeMember(@PathVariable Long groupId, @PathVariable Long userId) {
		User currentUser = currentUserResolver.requireCurrentUser();
		return groupService.removeMember(currentUser, groupId, userId);
	}

	@PutMapping("/{groupId}/members/{userId}/role")
	public GroupDetailsDto updateMemberRole(
			@PathVariable Long groupId,
			@PathVariable Long userId,
			@Valid @RequestBody UpdateGroupMemberRoleRequest request) {
		User currentUser = currentUserResolver.requireCurrentUser();
		return groupService.updateMemberRole(currentUser, groupId, userId, request);
	}

	@PostMapping("/{groupId}/invite-link")
	public InviteLinkDto generateInviteLink(@PathVariable Long groupId) {
		User currentUser = currentUserResolver.requireCurrentUser();
		return groupService.generateInviteLink(currentUser, groupId);
	}

	@DeleteMapping("/{groupId}/invite-link")
	public InviteLinkDto revokeInviteLink(@PathVariable Long groupId) {
		User currentUser = currentUserResolver.requireCurrentUser();
		return groupService.revokeInviteLink(currentUser, groupId);
	}

	@PostMapping("/join/{token}")
	public ConversationDto joinByInvite(@PathVariable String token) {
		User currentUser = currentUserResolver.requireCurrentUser();
		return groupService.joinByInvite(currentUser, token);
	}
}
