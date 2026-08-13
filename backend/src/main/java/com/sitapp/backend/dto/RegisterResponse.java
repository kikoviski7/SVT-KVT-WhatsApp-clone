package com.sitapp.backend.dto;

public record RegisterResponse(
		String message,
		UserSummaryDto user) {
}
