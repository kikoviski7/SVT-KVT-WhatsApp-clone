package com.sitapp.backend.dto;

import jakarta.validation.constraints.NotNull;

public record AddGroupMemberRequest(
		@NotNull Long userId) {
}
