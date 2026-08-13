package com.sitapp.backend.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.sitapp.backend.dto.PendingRegistrationDto;
import com.sitapp.backend.model.entity.User;
import com.sitapp.backend.model.enums.RegistrationStatus;
import com.sitapp.backend.model.enums.UserRole;
import com.sitapp.backend.repository.UserRepository;

@Service
public class AdminRegistrationService {

	private final UserRepository userRepository;
	private final MailNotificationService mailNotificationService;

	public AdminRegistrationService(
			UserRepository userRepository,
			MailNotificationService mailNotificationService) {
		this.userRepository = userRepository;
		this.mailNotificationService = mailNotificationService;
	}

	@Transactional(readOnly = true)
	public List<PendingRegistrationDto> listPending(User admin) {
		requireAdmin(admin);
		return userRepository.findByRegistrationStatusOrderByCreatedAtAsc(RegistrationStatus.PENDING).stream()
				.map(this::toDto)
				.toList();
	}

	@Transactional
	public PendingRegistrationDto approve(User admin, Long userId) {
		requireAdmin(admin);
		User user = requirePendingUser(userId);
		user.setRegistrationStatus(RegistrationStatus.APPROVED);
		userRepository.save(user);
		mailNotificationService.sendRegistrationDecision(user.getEmail(), user.getFirstName(), true);
		return toDto(user);
	}

	@Transactional
	public PendingRegistrationDto reject(User admin, Long userId) {
		requireAdmin(admin);
		User user = requirePendingUser(userId);
		user.setRegistrationStatus(RegistrationStatus.REJECTED);
		userRepository.save(user);
		mailNotificationService.sendRegistrationDecision(user.getEmail(), user.getFirstName(), false);
		return toDto(user);
	}

	private User requirePendingUser(Long userId) {
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
		if (user.getRegistrationStatus() != RegistrationStatus.PENDING) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Registration is not pending");
		}
		return user;
	}

	private void requireAdmin(User admin) {
		if (admin.getRole() != UserRole.SYSTEM_ADMIN) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin access required");
		}
	}

	private PendingRegistrationDto toDto(User user) {
		return new PendingRegistrationDto(
				user.getId(),
				user.getUsername(),
				user.getFirstName(),
				user.getLastName(),
				user.getPhone(),
				user.getEmail(),
				user.getRegistrationStatus(),
				user.getCreatedAt());
	}
}
