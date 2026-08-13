package com.sitapp.backend.dto;

import com.sitapp.backend.model.entity.User;

public final class UserMapper {

	private UserMapper() {
	}

	public static UserSummaryDto toSummary(User user) {
		return new UserSummaryDto(
				user.getId(),
				user.getUsername(),
				user.getFirstName(),
				user.getLastName(),
				user.getPhone(),
				user.getEmail(),
				user.getProfileImagePath(),
				user.getAbout(),
				user.getLastActivityAt(),
				user.getRole());
	}
}
