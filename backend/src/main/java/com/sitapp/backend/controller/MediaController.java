package com.sitapp.backend.controller;

import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.sitapp.backend.service.FileStorageService;

@RestController
@RequestMapping("/api/media")
public class MediaController {

	private final FileStorageService fileStorageService;

	public MediaController(FileStorageService fileStorageService) {
		this.fileStorageService = fileStorageService;
	}

	@GetMapping("/profiles/{filename}")
	public ResponseEntity<Resource> getProfileImage(@PathVariable String filename) {
		return serve("profiles/" + filename);
	}

	@GetMapping("/groups/{filename}")
	public ResponseEntity<Resource> getGroupImage(@PathVariable String filename) {
		return serve("groups/" + filename);
	}

	private ResponseEntity<Resource> serve(String relativePath) {
		Path path = fileStorageService.resolveStoredPath(relativePath);
		if (!Files.exists(path) || !Files.isRegularFile(path)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "File not found");
		}

		try {
			Resource resource = new UrlResource(path.toUri());
			String contentType = Files.probeContentType(path);
			if (contentType == null) {
				contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;
			}
			return ResponseEntity.ok()
					.header(HttpHeaders.CACHE_CONTROL, "private, max-age=86400")
					.contentType(MediaType.parseMediaType(contentType))
					.body(resource);
		} catch (Exception ex) {
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not read file");
		}
	}
}
