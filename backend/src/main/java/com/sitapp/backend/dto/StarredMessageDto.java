package com.sitapp.backend.dto;

import java.time.Instant;

public record StarredMessageDto(
		Long id,
		Instant starredAt,
		MessageDto message) {
}
