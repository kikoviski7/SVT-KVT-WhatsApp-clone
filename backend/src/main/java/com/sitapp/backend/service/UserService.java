package com.sitapp.backend.service;

import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.sitapp.backend.dto.ChangePasswordRequest;
import com.sitapp.backend.dto.UpdateProfileRequest;
import com.sitapp.backend.dto.UserMapper;
import com.sitapp.backend.dto.UserSummaryDto;
import com.sitapp.backend.model.entity.User;
import com.sitapp.backend.model.enums.RegistrationStatus;
import com.sitapp.backend.repository.UserRepository;

@Service
public class UserService {

	private final UserRepository userRepository;
	private final FileStorageService fileStorageService;
	private final PasswordEncoder passwordEncoder;
	private final MailNotificationService mailNotificationService;

	public UserService(
			UserRepository userRepository,
			FileStorageService fileStorageService,
			PasswordEncoder passwordEncoder,
			MailNotificationService mailNotificationService) {
		this.userRepository = userRepository;
		this.fileStorageService = fileStorageService;
		this.passwordEncoder = passwordEncoder;
		this.mailNotificationService = mailNotificationService;
	}

	@Transactional(readOnly = true)
	public List<UserSummaryDto> searchUsers(
			Long currentUserId,
			String query,
			Boolean hasProfileImage,
			Instant activeFrom,
			Instant activeTo) {
		String trimmed = query == null ? "" : query.trim();
		boolean hasFilters = hasProfileImage != null || activeFrom != null || activeTo != null;
		if (trimmed.isEmpty() && !hasFilters) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST,
					"Provide a search query or at least one filter");
		}

		return userRepository
				.searchApprovedUsers(currentUserId, trimmed, hasProfileImage, activeFrom, activeTo)
				.stream()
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

	@Transactional
	public UserSummaryDto updateProfile(User currentUser, UpdateProfileRequest request, MultipartFile profileImage) {
		String phone = request.phone().trim();
		String email = request.email().trim();

		userRepository.findByPhone(phone)
				.filter(existing -> !existing.getId().equals(currentUser.getId()))
				.ifPresent(existing -> {
					throw new ResponseStatusException(HttpStatus.CONFLICT, "Phone already taken");
				});
		userRepository.findByEmail(email)
				.filter(existing -> !existing.getId().equals(currentUser.getId()))
				.ifPresent(existing -> {
					throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already taken");
				});

		currentUser.setFirstName(request.firstName().trim());
		currentUser.setLastName(request.lastName().trim());
		currentUser.setPhone(phone);
		currentUser.setEmail(email);
		String about = request.about() == null ? "" : request.about().trim();
		currentUser.setAbout(about.isEmpty() ? "Hey there! I am using SitApp." : about);

		String storedPath = fileStorageService.storeProfileImage(profileImage);
		if (storedPath != null) {
			currentUser.setProfileImagePath(storedPath);
		}

		return UserMapper.toSummary(userRepository.save(currentUser));
	}

	@Transactional
	public void changePassword(User currentUser, ChangePasswordRequest request) {
		if (!passwordEncoder.matches(request.currentPassword(), currentUser.getPasswordHash())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
		}
		if (passwordEncoder.matches(request.newPassword(), currentUser.getPasswordHash())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "New password must be different");
		}

		currentUser.setPasswordHash(passwordEncoder.encode(request.newPassword()));
		userRepository.save(currentUser);
		mailNotificationService.sendPasswordChanged(currentUser.getEmail(), currentUser.getFirstName());
	}
}
