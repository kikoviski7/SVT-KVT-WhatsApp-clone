package com.sitapp.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReactToMessageRequest(
		@NotBlank @Size(max = 16) String emoji) {
}
