package com.sitapp.backend.security;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import com.sitapp.backend.model.entity.User;
import com.sitapp.backend.model.enums.RegistrationStatus;
import com.sitapp.backend.repository.UserRepository;

@Component
public class CurrentUserResolver {

	private final UserRepository userRepository;

	public CurrentUserResolver(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	public User requireCurrentUser() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUser principal)) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
		}

		User user = userRepository.findById(principal.getUser().getId())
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
