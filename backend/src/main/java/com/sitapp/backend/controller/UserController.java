package com.sitapp.backend.controller;

import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.sitapp.backend.dto.ChangePasswordRequest;
import com.sitapp.backend.dto.UpdateProfileRequest;
import com.sitapp.backend.dto.UserMapper;
import com.sitapp.backend.dto.UserSummaryDto;
import com.sitapp.backend.model.entity.User;
import com.sitapp.backend.security.CurrentUserResolver;
import com.sitapp.backend.service.UserService;

import jakarta.validation.Valid;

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
	public List<UserSummaryDto> searchUsers(@RequestParam("q") String query) {
		User currentUser = currentUserResolver.requireCurrentUser();
		return userService.searchUsers(currentUser.getId(), query);
	}

	@GetMapping
	public List<UserSummaryDto> listUsers() {
		User currentUser = currentUserResolver.requireCurrentUser();
		return userService.listApprovedUsers(currentUser.getId());
	}

	@GetMapping("/me")
	public UserSummaryDto me() {
		return UserMapper.toSummary(currentUserResolver.requireCurrentUser());
	}

	@PutMapping(path = "/me", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public UserSummaryDto updateMe(
			@Valid @ModelAttribute UpdateProfileRequest profile,
			@RequestParam(value = "profileImage", required = false) MultipartFile profileImage) {
		User currentUser = currentUserResolver.requireCurrentUser();
		return userService.updateProfile(currentUser, profile, profileImage);
	}

	@PutMapping("/me/password")
	public void changePassword(@Valid @RequestBody ChangePasswordRequest request) {
		User currentUser = currentUserResolver.requireCurrentUser();
		userService.changePassword(currentUser, request);
	}
}
