package com.sitapp.backend.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sitapp.backend.dto.PendingRegistrationDto;
import com.sitapp.backend.model.entity.User;
import com.sitapp.backend.security.CurrentUserResolver;
import com.sitapp.backend.service.AdminRegistrationService;

@RestController
@RequestMapping("/api/admin/registrations")
public class AdminRegistrationController {

	private final AdminRegistrationService adminRegistrationService;
	private final CurrentUserResolver currentUserResolver;

	public AdminRegistrationController(
			AdminRegistrationService adminRegistrationService,
			CurrentUserResolver currentUserResolver) {
		this.adminRegistrationService = adminRegistrationService;
		this.currentUserResolver = currentUserResolver;
	}

	@GetMapping("/pending")
	public List<PendingRegistrationDto> listPending() {
		User admin = currentUserResolver.requireCurrentUser();
		return adminRegistrationService.listPending(admin);
	}

	@PostMapping("/{userId}/approve")
	public PendingRegistrationDto approve(@PathVariable Long userId) {
		User admin = currentUserResolver.requireCurrentUser();
		return adminRegistrationService.approve(admin, userId);
	}

	@PostMapping("/{userId}/reject")
	public PendingRegistrationDto reject(@PathVariable Long userId) {
		User admin = currentUserResolver.requireCurrentUser();
		return adminRegistrationService.reject(admin, userId);
	}
}
