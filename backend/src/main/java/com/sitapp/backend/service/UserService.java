package com.sitapp.backend.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.sitapp.backend.dto.UserMapper;
import com.sitapp.backend.dto.UserSummaryDto;
import com.sitapp.backend.model.entity.User;
import com.sitapp.backend.model.enums.RegistrationStatus;
import com.sitapp.backend.repository.UserRepository;

@Service
public class UserService {

	private final UserRepository userRepository;

	public UserService(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@Transactional(readOnly = true)
	public List<UserSummaryDto> searchUsers(Long currentUserId, String query) {
		String trimmed = query == null ? "" : query.trim();
		if (trimmed.length() < 1) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Search query must not be empty");
		}

		return userRepository.searchApprovedUsers(currentUserId, trimmed).stream()
				.map(UserMapper::toSummary)
				.toList();
	}

	@Transactional(readOnly = true)
	public List<UserSummaryDto> listApprovedUsers(Long currentUserId) {
		return userRepository.findByRegistrationStatusOrderByUsernameAsc(RegistrationStatus.APPROVED).stream()
				.filter(user -> !user.getId().equals(currentUserId))
				.filter(user -> !user.isBlocked())
				.map(UserMapper::toSummary)
				.toList();
	}

	@Transactional(readOnly = true)
	public User requireApprovedUser(Long userId) {
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
		if (user.isBlocked() || user.getRegistrationStatus() != RegistrationStatus.APPROVED) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
		}
		return user;
	}
}
