package com.sitapp.backend.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MediaServiceClient {

	private static final Pattern ID_PATTERN = Pattern.compile("\"id\"\\s*:\\s*\"([^\"]+)\"");
	private static final Pattern TYPE_PATTERN = Pattern.compile("\"contentType\"\\s*:\\s*\"([^\"]+)\"");
	private static final Pattern SIZE_PATTERN = Pattern.compile("\"sizeBytes\"\\s*:\\s*(\\d+)");

	private final HttpClient httpClient = HttpClient.newBuilder()
			.connectTimeout(Duration.ofSeconds(10))
			.build();
	private final String mediaServiceBaseUrl;

	public MediaServiceClient(@Value("${app.media-service.base-url}") String mediaServiceBaseUrl) {
		this.mediaServiceBaseUrl = mediaServiceBaseUrl.replaceAll("/$", "");
	}

	public VoiceStored uploadVoice(MultipartFile file) {
		try {
			String boundary = "----SitAppBoundary" + UUID.randomUUID().toString().replace("-", "");
			String filename = file.getOriginalFilename() == null ? "voice.webm" : file.getOriginalFilename();
			String contentType = file.getContentType() == null ? "audio/webm" : file.getContentType();
			byte[] fileBytes = file.getBytes();

			byte[] body = buildMultipartBody(boundary, filename, contentType, fileBytes);
			HttpRequest request = HttpRequest.newBuilder()
					.uri(URI.create(mediaServiceBaseUrl + "/api/voice"))
					.timeout(Duration.ofSeconds(30))
					.header("Content-Type", "multipart/form-data; boundary=" + boundary)
					.POST(HttpRequest.BodyPublishers.ofByteArray(body))
					.build();

			HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
			if (response.statusCode() < 200 || response.statusCode() >= 300) {
				throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
						"Media service error: " + response.statusCode());
			}

			VoiceStored stored = parseVoiceStored(response.body());
			if (stored.id() == null || stored.id().isBlank()) {
				throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Media service returned empty response");
			}
			return stored;
		} catch (ResponseStatusException ex) {
			throw ex;
		} catch (Exception ex) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Could not reach media service");
		}
	}

	public String voiceUrl(String mediaId) {
		return mediaServiceBaseUrl + "/api/voice/" + mediaId;
	}

	private VoiceStored parseVoiceStored(String json) {
		Matcher idMatcher = ID_PATTERN.matcher(json);
		Matcher typeMatcher = TYPE_PATTERN.matcher(json);
		Matcher sizeMatcher = SIZE_PATTERN.matcher(json);
		String id = idMatcher.find() ? idMatcher.group(1) : null;
		String contentType = typeMatcher.find() ? typeMatcher.group(1) : "audio/webm";
		long sizeBytes = sizeMatcher.find() ? Long.parseLong(sizeMatcher.group(1)) : 0L;
		return new VoiceStored(id, contentType, sizeBytes);
	}

	private byte[] buildMultipartBody(String boundary, String filename, String contentType, byte[] fileBytes) {
		String preamble = "--" + boundary + "\r\n"
				+ "Content-Disposition: form-data; name=\"file\"; filename=\"" + filename + "\"\r\n"
				+ "Content-Type: " + contentType + "\r\n\r\n";
		String epilogue = "\r\n--" + boundary + "--\r\n";
		byte[] preambleBytes = preamble.getBytes(StandardCharsets.UTF_8);
		byte[] epilogueBytes = epilogue.getBytes(StandardCharsets.UTF_8);
		byte[] body = new byte[preambleBytes.length + fileBytes.length + epilogueBytes.length];
		System.arraycopy(preambleBytes, 0, body, 0, preambleBytes.length);
		System.arraycopy(fileBytes, 0, body, preambleBytes.length, fileBytes.length);
		System.arraycopy(epilogueBytes, 0, body, preambleBytes.length + fileBytes.length, epilogueBytes.length);
		return body;
	}

	public record VoiceStored(String id, String contentType, long sizeBytes) {
	}
}
