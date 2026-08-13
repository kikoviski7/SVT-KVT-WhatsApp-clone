package com.sitapp.backend.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sitapp.backend.dto.StarredMessageDto;
import com.sitapp.backend.model.entity.User;
import com.sitapp.backend.security.CurrentUserResolver;
import com.sitapp.backend.service.MessageService;

@RestController
@RequestMapping("/api/starred-messages")
public class StarredMessageController {

	private final MessageService messageService;
	private final CurrentUserResolver currentUserResolver;

	public StarredMessageController(MessageService messageService, CurrentUserResolver currentUserResolver) {
		this.messageService = messageService;
		this.currentUserResolver = currentUserResolver;
	}

	@GetMapping
	public List<StarredMessageDto> listStarredMessages() {
		User currentUser = currentUserResolver.requireCurrentUser();
		return messageService.listStarredMessages(currentUser);
	}
}
