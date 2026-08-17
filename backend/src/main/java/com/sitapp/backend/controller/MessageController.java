package com.sitapp.backend.controller;

import java.util.List;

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

import com.sitapp.backend.dto.ForwardMessageRequest;
import com.sitapp.backend.dto.MessageDto;
import com.sitapp.backend.dto.ReactToMessageRequest;
import com.sitapp.backend.dto.SendMessageRequest;
import com.sitapp.backend.model.entity.User;
import com.sitapp.backend.security.CurrentUserResolver;
import com.sitapp.backend.service.MessageService;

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
			@RequestParam(value = "q", required = false) String query) {
		User currentUser = currentUserResolver.requireCurrentUser();
		return messageService.listMessages(currentUser, conversationId, query);
	}

	@PostMapping
	public MessageDto sendMessage(
			@PathVariable Long conversationId,
			@Valid @RequestBody SendMessageRequest body) {
		User currentUser = currentUserResolver.requireCurrentUser();
		return messageService.sendTextMessage(currentUser, conversationId, body);
	}

	@PostMapping(path = "/voice", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public MessageDto sendVoiceMessage(
			@PathVariable Long conversationId,
			@RequestPart("file") MultipartFile file,
			@RequestParam(value = "durationMs", required = false) Integer durationMs) {
		User currentUser = currentUserResolver.requireCurrentUser();
		return messageService.sendVoiceMessage(currentUser, conversationId, file, durationMs);
	}

	@PostMapping("/{messageId}/forward")
	public MessageDto forwardMessage(
			@PathVariable Long conversationId,
			@PathVariable Long messageId,
			@Valid @RequestBody ForwardMessageRequest body) {
		User currentUser = currentUserResolver.requireCurrentUser();
		return messageService.forwardMessage(currentUser, conversationId, messageId, body);
	}

	@PutMapping("/{messageId}/reactions")
	public MessageDto reactToMessage(
			@PathVariable Long conversationId,
			@PathVariable Long messageId,
			@Valid @RequestBody ReactToMessageRequest body) {
		User currentUser = currentUserResolver.requireCurrentUser();
		return messageService.reactToMessage(currentUser, conversationId, messageId, body);
	}

	@DeleteMapping("/{messageId}/reactions")
	public MessageDto removeReaction(
			@PathVariable Long conversationId,
			@PathVariable Long messageId) {
		User currentUser = currentUserResolver.requireCurrentUser();
		return messageService.removeReaction(currentUser, conversationId, messageId);
	}

	@PutMapping("/{messageId}/star")
	public MessageDto starMessage(
			@PathVariable Long conversationId,
			@PathVariable Long messageId) {
		User currentUser = currentUserResolver.requireCurrentUser();
		return messageService.starMessage(currentUser, conversationId, messageId);
	}

	@DeleteMapping("/{messageId}/star")
	public MessageDto unstarMessage(
			@PathVariable Long conversationId,
			@PathVariable Long messageId) {
		User currentUser = currentUserResolver.requireCurrentUser();
		return messageService.unstarMessage(currentUser, conversationId, messageId);
	}
}
