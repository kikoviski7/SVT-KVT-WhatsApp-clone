package com.sitapp.media.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.sitapp.media.dto.VoiceUploadResponse;

@Service
public class VoiceStorageService {

	private static final Set<String> ALLOWED_TYPES = Set.of(
			"audio/webm",
			"audio/ogg",
			"audio/mpeg",
			"audio/mp4",
			"audio/wav",
			"audio/x-wav",
			"audio/wave");

	private final Path storageRoot;
	private final Map<String, StoredVoice> index = new ConcurrentHashMap<>();

	public VoiceStorageService(@Value("${app.voice-storage-dir}") String storageDir) throws IOException {
		this.storageRoot = Paths.get(storageDir).toAbsolutePath().normalize();
		Files.createDirectories(storageRoot);
	}

	public VoiceUploadResponse store(MultipartFile file) {
		if (file == null || file.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Voice file is required");
		}
		String contentType = file.getContentType();
		String normalizedType = normalizeContentType(contentType);
		if (normalizedType == null || !ALLOWED_TYPES.contains(normalizedType)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported audio type");
		}

		String id = UUID.randomUUID().toString().replace("-", "");
		String extension = extensionFor(normalizedType);
		Path destination = storageRoot.resolve(id + extension);
		try {
			Files.copy(file.getInputStream(), destination);
		} catch (IOException ex) {
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not store voice file");
		}

		index.put(id, new StoredVoice(destination, normalizedType, file.getSize()));
		return new VoiceUploadResponse(id, normalizedType, file.getSize());
	}

	public StoredVoice require(String id) {
		StoredVoice stored = index.get(id);
		if (stored != null && Files.exists(stored.path())) {
			return stored;
		}
		// Recover after restart by scanning filename prefix
		try (var stream = Files.list(storageRoot)) {
			Path found = stream
					.filter(path -> path.getFileName().toString().startsWith(id))
					.findFirst()
					.orElse(null);
			if (found == null) {
				throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Voice not found");
			}
			String contentType = contentTypeFor(found.getFileName().toString());
			StoredVoice recovered = new StoredVoice(found, contentType, Files.size(found));
			index.put(id, recovered);
			return recovered;
		} catch (IOException ex) {
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not read voice file");
		}
	}

	public Resource asResource(StoredVoice stored) {
		try {
			Resource resource = new UrlResource(stored.path().toUri());
			if (!resource.exists() || !resource.isReadable()) {
				throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Voice not found");
			}
			return resource;
		} catch (IOException ex) {
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not read voice file");
		}
	}

	private String normalizeContentType(String contentType) {
		if (contentType == null || contentType.isBlank()) {
			return null;
		}
		int semicolon = contentType.indexOf(';');
		return (semicolon >= 0 ? contentType.substring(0, semicolon) : contentType).trim().toLowerCase();
	}

	private String extensionFor(String contentType) {
		return switch (contentType) {
			case "audio/ogg" -> ".ogg";
			case "audio/mpeg" -> ".mp3";
			case "audio/mp4" -> ".m4a";
			case "audio/wav", "audio/x-wav", "audio/wave" -> ".wav";
			default -> ".webm";
		};
	}

	private String contentTypeFor(String filename) {
		String lower = filename.toLowerCase();
		if (lower.endsWith(".ogg")) {
			return "audio/ogg";
		}
		if (lower.endsWith(".mp3")) {
			return "audio/mpeg";
		}
		if (lower.endsWith(".m4a")) {
			return "audio/mp4";
		}
		if (lower.endsWith(".wav")) {
			return "audio/wav";
		}
		return "audio/webm";
	}

	public record StoredVoice(Path path, String contentType, long sizeBytes) {
	}
}
