package com.sitapp.backend.dto;

import java.time.Instant;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BlockUserRequest(
		@NotBlank @Size(max = 500) String reason,
		/** Null = permanent block. */
		Instant until) {
}
