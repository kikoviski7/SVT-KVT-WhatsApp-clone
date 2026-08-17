package com.sitapp.media.controller;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.sitapp.media.dto.VoiceUploadResponse;
import com.sitapp.media.service.VoiceStorageService;
import com.sitapp.media.service.VoiceStorageService.StoredVoice;

@RestController
@RequestMapping("/api/voice")
public class VoiceController {

	private final VoiceStorageService voiceStorageService;

	public VoiceController(VoiceStorageService voiceStorageService) {
		this.voiceStorageService = voiceStorageService;
	}

	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public VoiceUploadResponse upload(@RequestPart("file") MultipartFile file) {
		return voiceStorageService.store(file);
	}

	@GetMapping("/{id}")
	public ResponseEntity<Resource> download(@PathVariable String id) {
		StoredVoice stored = voiceStorageService.require(id);
		Resource resource = voiceStorageService.asResource(stored);
		return ResponseEntity.ok()
				.header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + id + "\"")
				.contentType(MediaType.parseMediaType(stored.contentType()))
				.body(resource);
	}
}
