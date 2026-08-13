package com.sitapp.backend.dto;

import com.sitapp.backend.model.enums.GroupMemberRole;

import jakarta.validation.constraints.NotNull;

public record UpdateGroupMemberRoleRequest(
		@NotNull GroupMemberRole role) {
}
