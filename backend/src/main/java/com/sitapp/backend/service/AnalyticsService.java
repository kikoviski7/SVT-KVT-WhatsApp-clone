package com.sitapp.backend.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.sitapp.backend.dto.AnalyticsOverviewDto;
import com.sitapp.backend.dto.NamedCountDto;
import com.sitapp.backend.dto.PeriodCountDto;
import com.sitapp.backend.model.entity.User;
import com.sitapp.backend.model.enums.AnalyticsGranularity;
import com.sitapp.backend.model.enums.MessageType;
import com.sitapp.backend.model.enums.UserRole;
import com.sitapp.backend.repository.GroupChatRepository;
import com.sitapp.backend.repository.MessageRepository;
import com.sitapp.backend.repository.UserRepository;

@Service
public class AnalyticsService {

	private final UserRepository userRepository;
	private final MessageRepository messageRepository;
	private final GroupChatRepository groupChatRepository;

	public AnalyticsService(
			UserRepository userRepository,
			MessageRepository messageRepository,
			GroupChatRepository groupChatRepository) {
		this.userRepository = userRepository;
		this.messageRepository = messageRepository;
		this.groupChatRepository = groupChatRepository;
	}

	@Transactional(readOnly = true)
	public AnalyticsOverviewDto overview(
			User admin,
			Instant from,
			Instant to,
			AnalyticsGranularity granularity) {
		requireAdmin(admin);
		if (from == null || to == null || !to.isAfter(from)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Valid from/to range is required");
		}

		AnalyticsGranularity grain = granularity == null ? AnalyticsGranularity.DAY : granularity;

		long registeredUsers = userRepository.countByCreatedAtBetween(from, to);
		long activeUsers = messageRepository.countDistinctSendersBetween(from, to);
		long textMessages = messageRepository.countBySentAtBetweenAndType(from, to, MessageType.TEXT);
		long voiceMessages = messageRepository.countBySentAtBetweenAndType(from, to, MessageType.VOICE);
		long totalMessages = messageRepository.countBySentAtBetween(from, to);
		long groupsCreated = groupChatRepository.countByCreatedAtBetween(from, to);

		List<NamedCountDto> topUsers = messageRepository
				.findTopUsersByMessageCount(from, to, PageRequest.of(0, 10))
				.stream()
				.map(row -> new NamedCountDto(
						(Long) row[0],
						row[2] + " " + row[3] + " (" + row[1] + ")",
						(Long) row[4]))
				.toList();

		List<NamedCountDto> topGroups = messageRepository
				.findTopGroupsByMessageCount(from, to, PageRequest.of(0, 10))
				.stream()
				.map(row -> new NamedCountDto((Long) row[0], (String) row[1], (Long) row[2]))
				.toList();

		List<PeriodCountDto> messageSeries = buildMessageSeries(
				messageRepository.findSentAtsBetween(from, to), grain);
		List<PeriodCountDto> activeUserSeries = buildActiveUserSeries(
				messageRepository.findSenderActivityBetween(from, to), grain);

		return new AnalyticsOverviewDto(
				from,
				to,
				grain,
				registeredUsers,
				activeUsers,
				textMessages,
				voiceMessages,
				totalMessages,
				groupsCreated,
				topUsers,
				topGroups,
				messageSeries,
				activeUserSeries);
	}

	private List<PeriodCountDto> buildMessageSeries(List<Instant> sentAts, AnalyticsGranularity grain) {
		Map<String, Long> buckets = new LinkedHashMap<>();
		for (Instant sentAt : sentAts) {
			String key = bucketKey(sentAt, grain);
			buckets.merge(key, 1L, Long::sum);
		}
		List<PeriodCountDto> result = new ArrayList<>();
		for (Map.Entry<String, Long> entry : buckets.entrySet()) {
			result.add(new PeriodCountDto(entry.getKey(), entry.getValue()));
		}
		return result;
	}

	private List<PeriodCountDto> buildActiveUserSeries(List<Object[]> rows, AnalyticsGranularity grain) {
		Map<String, Set<Long>> buckets = new LinkedHashMap<>();
		for (Object[] row : rows) {
			Long userId = (Long) row[0];
			Instant sentAt = (Instant) row[1];
			String key = bucketKey(sentAt, grain);
			buckets.computeIfAbsent(key, ignored -> new LinkedHashSet<>()).add(userId);
		}
		List<PeriodCountDto> result = new ArrayList<>();
		for (Map.Entry<String, Set<Long>> entry : buckets.entrySet()) {
			result.add(new PeriodCountDto(entry.getKey(), entry.getValue().size()));
		}
		return result;
	}

	private String bucketKey(Instant instant, AnalyticsGranularity grain) {
		LocalDate date = instant.atZone(ZoneOffset.UTC).toLocalDate();
		return switch (grain) {
			case DAY -> date.format(DateTimeFormatter.ISO_LOCAL_DATE);
			case WEEK -> {
				WeekFields weeks = WeekFields.of(Locale.UK);
				int week = date.get(weeks.weekOfWeekBasedYear());
				int year = date.get(weeks.weekBasedYear());
				yield year + "-W" + String.format("%02d", week);
			}
			case MONTH -> date.format(DateTimeFormatter.ofPattern("yyyy-MM"));
			case YEAR -> String.valueOf(date.getYear());
		};
	}

	private void requireAdmin(User admin) {
		if (admin.getRole() != UserRole.SYSTEM_ADMIN) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin access required");
		}
	}
}
