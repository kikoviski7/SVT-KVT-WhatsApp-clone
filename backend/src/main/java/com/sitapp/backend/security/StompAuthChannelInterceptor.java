package com.sitapp.backend.security;

import java.util.List;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

@Component
public class StompAuthChannelInterceptor implements ChannelInterceptor {

	private final JwtService jwtService;

	public StompAuthChannelInterceptor(JwtService jwtService) {
		this.jwtService = jwtService;
	}

	@Override
	public Message<?> preSend(Message<?> message, MessageChannel channel) {
		StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
		if (accessor == null || accessor.getCommand() != StompCommand.CONNECT) {
			return message;
		}

		String token = resolveToken(accessor);
		if (token == null || !jwtService.isValid(token)) {
			throw new IllegalArgumentException("Missing or invalid JWT for WebSocket CONNECT");
		}

		Long userId = jwtService.extractUserId(token);
		UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
				userId,
				null,
				List.of(new SimpleGrantedAuthority("ROLE_USER")));
		accessor.setUser(authentication);
		return message;
	}

	private String resolveToken(StompHeaderAccessor accessor) {
		String auth = accessor.getFirstNativeHeader("Authorization");
		if (auth != null && auth.startsWith("Bearer ")) {
			return auth.substring(7).trim();
		}
		List<String> tokenHeaders = accessor.getNativeHeader("token");
		if (tokenHeaders != null && !tokenHeaders.isEmpty()) {
			return tokenHeaders.getFirst();
		}
		return null;
	}
}
