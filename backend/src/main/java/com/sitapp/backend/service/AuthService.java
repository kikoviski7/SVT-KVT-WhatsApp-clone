package com.sitapp.backend.service;

import java.time.Instant;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.sitapp.backend.dto.AuthResponse;
import com.sitapp.backend.dto.LoginRequest;
import com.sitapp.backend.dto.RegisterRequest;
import com.sitapp.backend.dto.RegisterResponse;
import com.sitapp.backend.dto.UserMapper;
import com.sitapp.backend.model.entity.User;
import com.sitapp.backend.model.enums.RegistrationStatus;
import com.sitapp.backend.model.enums.UserRole;
import com.sitapp.backend.repository.UserRepository;
import com.sitapp.backend.security.JwtService;

@Service
public class AuthService {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;
	private final AdminUserService adminUserService;

	public AuthService(
			UserRepository userRepository,
			PasswordEncoder passwordEncoder,
			JwtService jwtService,
			AdminUserService adminUserService) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
		this.adminUserService = adminUserService;
	}

	@Transactional
	public RegisterResponse register(RegisterRequest request) {
		if (userRepository.existsByUsername(request.username())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already taken");
		}
		if (userRepository.existsByEmail(request.email())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already taken");
		}
		if (userRepository.existsByPhone(request.phone())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Phone already taken");
		}

		User user = new User();
		user.setUsername(request.username().trim());
		user.setPasswordHash(passwordEncoder.encode(request.password()));
		user.setFirstName(request.firstName().trim());
		user.setLastName(request.lastName().trim());
		user.setPhone(request.phone().trim());
		user.setEmail(request.email().trim());
		user.setRole(UserRole.USER);
		user.setRegistrationStatus(RegistrationStatus.PENDING);
		user.setAbout("Hey there! I am using SitApp.");
		userRepository.save(user);

		return new RegisterResponse(
				"Registration submitted. Wait for admin approval before logging in.",
				UserMapper.toSummary(user));
	}

	@Transactional
	public AuthResponse login(LoginRequest request) {
		User user = userRepository.findByUsername(request.username().trim())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));

		if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
		}
		adminUserService.ensureNotBlocked(user);
		if (user.getRegistrationStatus() != RegistrationStatus.APPROVED) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Registration is not approved yet");
		}

		user.setLastActivityAt(Instant.now());
		userRepository.save(user);

		String token = jwtService.generateToken(user.getId(), user.getUsername(), user.getRole().name());
		return new AuthResponse(token, UserMapper.toSummary(user));
	}
}
