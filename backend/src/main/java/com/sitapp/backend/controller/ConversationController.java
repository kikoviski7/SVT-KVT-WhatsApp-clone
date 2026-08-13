package com.sitapp.backend.controller;

import java.time.Instant;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sitapp.backend.dto.ConversationDto;
import com.sitapp.backend.model.entity.User;
import com.sitapp.backend.security.CurrentUserResolver;
import com.sitapp.backend.service.ConversationService;

@RestController
@RequestMapping("/api/conversations")
public class ConversationController {

	private final ConversationService conversationService;
	private final CurrentUserResolver currentUserResolver;

	public ConversationController(
			ConversationService conversationService,
			CurrentUserResolver currentUserResolver) {
		this.conversationService = conversationService;
		this.currentUserResolver = currentUserResolver;
	}

	@GetMapping
	public List<ConversationDto> listConversations(
			@RequestParam(value = "activeFrom", required = false)
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant activeFrom,
			@RequestParam(value = "activeTo", required = false)
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant activeTo) {
		User currentUser = currentUserResolver.requireCurrentUser();
		return conversationService.listConversations(currentUser, activeFrom, activeTo);
	}

	@PostMapping("/direct/{otherUserId}")
	public ConversationDto openOrGetDirectConversation(@PathVariable Long otherUserId) {
		User currentUser = currentUserResolver.requireCurrentUser();
		return conversationService.openOrGetDirectConversation(currentUser, otherUserId);
	}

	@GetMapping("/{conversationId}")
	public ConversationDto getConversation(@PathVariable Long conversationId) {
		User currentUser = currentUserResolver.requireCurrentUser();
		return conversationService.getConversationForUser(currentUser, conversationId);
	}
}
