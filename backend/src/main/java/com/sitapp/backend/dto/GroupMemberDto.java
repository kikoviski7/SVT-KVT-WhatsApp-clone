package com.sitapp.backend.dto;

import com.sitapp.backend.model.enums.GroupMemberRole;

public record GroupMemberDto(
		Long userId,
		String username,
		String firstName,
		String lastName,
		String profileImagePath,
		GroupMemberRole role) {
}
