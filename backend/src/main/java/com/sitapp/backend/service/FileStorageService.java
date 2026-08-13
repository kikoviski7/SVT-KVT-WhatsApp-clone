package com.sitapp.backend.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FileStorageService {

	private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
			"image/jpeg",
			"image/png",
			"image/webp",
			"image/gif");

	private final Path uploadRoot;

	public FileStorageService(@Value("${app.upload-dir}") String uploadDir) throws IOException {
		this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
		Files.createDirectories(uploadRoot.resolve("profiles"));
		Files.createDirectories(uploadRoot.resolve("groups"));
	}

	public String storeProfileImage(MultipartFile file) {
		return storeImage(file, "profiles");
	}

	public String storeGroupImage(MultipartFile file) {
		return storeImage(file, "groups");
	}

	public Path resolveStoredPath(String relativePath) {
		Path resolved = uploadRoot.resolve(relativePath).normalize();
		if (!resolved.startsWith(uploadRoot)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid media path");
		}
		return resolved;
	}

	private String storeImage(MultipartFile file, String folder) {
		if (file == null || file.isEmpty()) {
			return null;
		}

		String contentType = file.getContentType();
		if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Image must be JPEG, PNG, WEBP, or GIF");
		}

		String extension = extensionFor(contentType);
		String filename = UUID.randomUUID() + extension;
		Path destination = uploadRoot.resolve(folder).resolve(filename);

		try {
			Files.copy(file.getInputStream(), destination);
		} catch (IOException ex) {
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not store image");
		}

		return folder + "/" + filename;
	}

	private String extensionFor(String contentType) {
		return switch (contentType) {
			case "image/png" -> ".png";
			case "image/webp" -> ".webp";
			case "image/gif" -> ".gif";
			default -> ".jpg";
		};
	}
}
