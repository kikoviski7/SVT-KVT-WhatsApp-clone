package com.sitapp.backend.dto;

import jakarta.validation.constraints.NotNull;

public record ForwardMessageRequest(
		@NotNull Long targetConversationId) {
}
