package com.sitapp.backend.dto;

import java.time.Instant;

import com.sitapp.backend.model.enums.RegistrationStatus;
import com.sitapp.backend.model.enums.UserRole;

public record AdminUserDto(
		Long id,
		String username,
		String firstName,
		String lastName,
		String phone,
		String email,
		UserRole role,
		RegistrationStatus registrationStatus,
		boolean blocked,
		boolean permanentBlock,
		String blockReason,
		Instant blockedAt,
		Instant blockUntil,
		Instant lastActivityAt) {
}
