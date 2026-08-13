package com.sitapp.backend.dto;

public record AuthResponse(
		String token,
		UserSummaryDto user) {
}
