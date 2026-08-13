package com.sitapp.backend.dto;

public record InviteLinkDto(
		String token,
		boolean active,
		String joinPath) {
}
