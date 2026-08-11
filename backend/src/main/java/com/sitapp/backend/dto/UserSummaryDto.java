package com.sitapp.backend.dto;

import java.time.Instant;

public record UserSummaryDto(
		Long id,
		String username,
		String firstName,
		String lastName,
		String phone,
		String email,
		String profileImagePath,
		String about,
		Instant lastActivityAt) {
}
