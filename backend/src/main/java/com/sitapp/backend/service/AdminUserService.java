package com.sitapp.backend.service;

import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.sitapp.backend.dto.AdminUserDto;
import com.sitapp.backend.dto.BlockUserRequest;
import com.sitapp.backend.model.entity.User;
import com.sitapp.backend.model.enums.RegistrationStatus;
import com.sitapp.backend.model.enums.UserRole;
import com.sitapp.backend.repository.UserRepository;

@Service
public class AdminUserService {

	private final UserRepository userRepository;

	public AdminUserService(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@Transactional
	public List<AdminUserDto> listUsers(User admin) {
		requireAdmin(admin);
		return userRepository.findByRegistrationStatusOrderByUsernameAsc(RegistrationStatus.APPROVED).stream()
				.map(user -> {
					clearExpiredBlock(user);
					return toDto(user);
				})
				.toList();
	}

	@Transactional
	public AdminUserDto blockUser(User admin, Long userId, BlockUserRequest request) {
		requireAdmin(admin);
		User user = requireManagedUser(admin, userId);

		Instant until = request.until();
		if (until != null && !until.isAfter(Instant.now())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Temporary block end must be in the future");
		}

		user.setBlocked(true);
		user.setBlockReason(request.reason().trim());
		user.setBlockedAt(Instant.now());
		user.setBlockUntil(until);
		return toDto(userRepository.save(user));
	}

	@Transactional
	public AdminUserDto unblockUser(User admin, Long userId) {
		requireAdmin(admin);
		User user = requireManagedUser(admin, userId);
		clearBlock(user);
		return toDto(userRepository.save(user));
	}

	@Transactional
	public boolean ensureNotBlocked(User user) {
		clearExpiredBlock(user);
		if (user.isBlocked()) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User is blocked");
		}
		return true;
	}

	private User requireManagedUser(User admin, Long userId) {
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
		if (user.getId().equals(admin.getId())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot block yourself");
		}
		if (user.getRole() == UserRole.SYSTEM_ADMIN) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot block a system admin");
		}
		if (user.getRegistrationStatus() != RegistrationStatus.APPROVED) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "User is not an approved account");
		}
		return user;
	}

	private void clearExpiredBlock(User user) {
		if (user.isBlocked()
				&& user.getBlockUntil() != null
				&& !user.getBlockUntil().isAfter(Instant.now())) {
			clearBlock(user);
			userRepository.save(user);
		}
	}

	private void clearBlock(User user) {
		user.setBlocked(false);
		user.setBlockReason(null);
		user.setBlockedAt(null);
		user.setBlockUntil(null);
	}

	private void requireAdmin(User admin) {
		if (admin.getRole() != UserRole.SYSTEM_ADMIN) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin access required");
		}
	}

	private AdminUserDto toDto(User user) {
		return new AdminUserDto(
				user.getId(),
				user.getUsername(),
				user.getFirstName(),
				user.getLastName(),
				user.getPhone(),
				user.getEmail(),
				user.getRole(),
				user.getRegistrationStatus(),
				user.isBlocked(),
				user.isBlocked() && user.getBlockUntil() == null,
				user.getBlockReason(),
				user.getBlockedAt(),
				user.getBlockUntil(),
				user.getLastActivityAt());
	}
}
