package com.sitapp.backend.security;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import com.sitapp.backend.model.entity.User;
import com.sitapp.backend.model.enums.RegistrationStatus;
import com.sitapp.backend.repository.UserRepository;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Temporary current-user resolution via X-User-Id header.
 * Replaced by JWT in a later step.
 */
@Component
public class CurrentUserResolver {

	public static final String USER_ID_HEADER = "X-User-Id";

	private final UserRepository userRepository;

	public CurrentUserResolver(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	public User requireCurrentUser(HttpServletRequest request) {
		String raw = request.getHeader(USER_ID_HEADER);
		if (raw == null || raw.isBlank()) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing " + USER_ID_HEADER + " header");
		}

		Long userId;
		try {
			userId = Long.valueOf(raw.trim());
		} catch (NumberFormatException ex) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid " + USER_ID_HEADER + " header");
		}

		User user = userRepository.findById(userId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unknown user"));

		if (user.isBlocked()) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User is blocked");
		}
		if (user.getRegistrationStatus() != RegistrationStatus.APPROVED) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User registration is not approved");
		}

		return user;
	}
}
