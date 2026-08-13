package com.sitapp.backend.dto;

import java.util.List;

public record GroupDetailsDto(
		ConversationDto conversation,
		List<GroupMemberDto> members) {
}
