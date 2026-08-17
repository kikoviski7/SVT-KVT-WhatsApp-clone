package com.sitapp.media.dto;

public record VoiceUploadResponse(
		String id,
		String contentType,
		long sizeBytes) {
}
