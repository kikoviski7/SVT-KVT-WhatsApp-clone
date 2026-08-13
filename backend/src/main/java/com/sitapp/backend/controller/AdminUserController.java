package com.sitapp.backend.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sitapp.backend.dto.AdminUserDto;
import com.sitapp.backend.dto.BlockUserRequest;
import com.sitapp.backend.model.entity.User;
import com.sitapp.backend.security.CurrentUserResolver;
import com.sitapp.backend.service.AdminUserService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

	private final AdminUserService adminUserService;
	private final CurrentUserResolver currentUserResolver;

	public AdminUserController(AdminUserService adminUserService, CurrentUserResolver currentUserResolver) {
		this.adminUserService = adminUserService;
		this.currentUserResolver = currentUserResolver;
	}

	@GetMapping
	public List<AdminUserDto> listUsers() {
		User admin = currentUserResolver.requireCurrentUser();
		return adminUserService.listUsers(admin);
	}

	@PostMapping("/{userId}/block")
	public AdminUserDto blockUser(@PathVariable Long userId, @Valid @RequestBody BlockUserRequest request) {
		User admin = currentUserResolver.requireCurrentUser();
		return adminUserService.blockUser(admin, userId, request);
	}

	@PostMapping("/{userId}/unblock")
	public AdminUserDto unblockUser(@PathVariable Long userId) {
		User admin = currentUserResolver.requireCurrentUser();
		return adminUserService.unblockUser(admin, userId);
	}
}
