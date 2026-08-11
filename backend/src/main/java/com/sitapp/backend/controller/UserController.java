package com.sitapp.backend.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sitapp.backend.dto.UserSummaryDto;
import com.sitapp.backend.model.entity.User;
import com.sitapp.backend.security.CurrentUserResolver;
import com.sitapp.backend.service.UserService;

import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/users")
public class UserController {

	private final UserService userService;
	private final CurrentUserResolver currentUserResolver;

	public UserController(UserService userService, CurrentUserResolver currentUserResolver) {
		this.userService = userService;
		this.currentUserResolver = currentUserResolver;
	}

	@GetMapping("/search")
	public List<UserSummaryDto> searchUsers(
			@RequestParam("q") String query,
			HttpServletRequest request) {
		User currentUser = currentUserResolver.requireCurrentUser(request);
		return userService.searchUsers(currentUser.getId(), query);
	}

	@GetMapping
	public List<UserSummaryDto> listUsers(HttpServletRequest request) {
		User currentUser = currentUserResolver.requireCurrentUser(request);
		return userService.listApprovedUsers(currentUser.getId());
	}

	@GetMapping("/me")
	public UserSummaryDto me(HttpServletRequest request) {
		User currentUser = currentUserResolver.requireCurrentUser(request);
		return com.sitapp.backend.dto.UserMapper.toSummary(currentUser);
	}
}
