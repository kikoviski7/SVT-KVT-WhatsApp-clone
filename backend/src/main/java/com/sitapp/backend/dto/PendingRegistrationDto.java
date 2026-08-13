package com.sitapp.backend.dto;

import java.time.Instant;

import com.sitapp.backend.model.enums.RegistrationStatus;

public record PendingRegistrationDto(
		Long id,
		String username,
		String firstName,
		String lastName,
		String phone,
		String email,
		RegistrationStatus registrationStatus,
		Instant createdAt) {
}
