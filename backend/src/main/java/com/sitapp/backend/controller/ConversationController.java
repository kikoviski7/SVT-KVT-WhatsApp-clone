package com.sitapp.backend.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sitapp.backend.dto.ConversationDto;
import com.sitapp.backend.model.entity.User;
import com.sitapp.backend.security.CurrentUserResolver;
import com.sitapp.backend.service.ConversationService;

import jakarta.servlet.http.HttpServletRequest;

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
	public List<ConversationDto> listConversations(HttpServletRequest request) {
		User currentUser = currentUserResolver.requireCurrentUser(request);
		return conversationService.listConversations(currentUser);
	}

	@PostMapping("/direct/{otherUserId}")
	public ConversationDto openOrGetDirectConversation(
			@PathVariable Long otherUserId,
			HttpServletRequest request) {
		User currentUser = currentUserResolver.requireCurrentUser(request);
		return conversationService.openOrGetDirectConversation(currentUser, otherUserId);
	}

	@GetMapping("/{conversationId}")
	public ConversationDto getConversation(
			@PathVariable Long conversationId,
			HttpServletRequest request) {
		User currentUser = currentUserResolver.requireCurrentUser(request);
		return conversationService.getConversationForUser(currentUser, conversationId);
	}
}
