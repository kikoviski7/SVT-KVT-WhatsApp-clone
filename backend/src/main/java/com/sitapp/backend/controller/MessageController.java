package com.sitapp.backend.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sitapp.backend.dto.MessageDto;
import com.sitapp.backend.dto.SendMessageRequest;
import com.sitapp.backend.model.entity.User;
import com.sitapp.backend.security.CurrentUserResolver;
import com.sitapp.backend.service.MessageService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/conversations/{conversationId}/messages")
public class MessageController {

	private final MessageService messageService;
	private final CurrentUserResolver currentUserResolver;

	public MessageController(MessageService messageService, CurrentUserResolver currentUserResolver) {
		this.messageService = messageService;
		this.currentUserResolver = currentUserResolver;
	}

	@GetMapping
	public List<MessageDto> listMessages(
			@PathVariable Long conversationId,
			HttpServletRequest request) {
		User currentUser = currentUserResolver.requireCurrentUser(request);
		return messageService.listMessages(currentUser, conversationId);
	}

	@PostMapping
	public MessageDto sendMessage(
			@PathVariable Long conversationId,
			@Valid @RequestBody SendMessageRequest body,
			HttpServletRequest request) {
		User currentUser = currentUserResolver.requireCurrentUser(request);
		return messageService.sendTextMessage(currentUser, conversationId, body);
	}
}
