package com.sitapp.backend.security;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import com.sitapp.backend.model.entity.User;
import com.sitapp.backend.model.enums.RegistrationStatus;
import com.sitapp.backend.repository.UserRepository;
import com.sitapp.backend.service.AdminUserService;

@Component
public class CurrentUserResolver {

	private final UserRepository userRepository;
	private final AdminUserService adminUserService;

	public CurrentUserResolver(UserRepository userRepository, AdminUserService adminUserService) {
		this.userRepository = userRepository;
		this.adminUserService = adminUserService;
	}

	public User requireCurrentUser() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUser principal)) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
		}

		User user = userRepository.findById(principal.getUser().getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unknown user"));

		adminUserService.ensureNotBlocked(user);
		if (user.getRegistrationStatus() != RegistrationStatus.APPROVED) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User registration is not approved");
		}

		return user;
	}
}
