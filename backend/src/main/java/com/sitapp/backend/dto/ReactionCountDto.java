package com.sitapp.backend.dto;

public record ReactionCountDto(
		String emoji,
		int count,
		boolean reactedByMe) {
}
