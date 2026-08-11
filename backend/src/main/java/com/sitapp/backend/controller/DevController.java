package com.sitapp.backend.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sitapp.backend.dto.UserMapper;
import com.sitapp.backend.dto.UserSummaryDto;
import com.sitapp.backend.model.enums.RegistrationStatus;
import com.sitapp.backend.repository.UserRepository;

/**
 * Temporary endpoints for local UI bootstrap before JWT login exists.
 */
@RestController
@RequestMapping("/api/dev")
public class DevController {

	private final UserRepository userRepository;

	public DevController(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@GetMapping("/approved-users")
	public List<UserSummaryDto> listApprovedUsers() {
		return userRepository.findByRegistrationStatusOrderByUsernameAsc(RegistrationStatus.APPROVED).stream()
				.filter(user -> !user.isBlocked())
				.map(UserMapper::toSummary)
				.toList();
	}
}
