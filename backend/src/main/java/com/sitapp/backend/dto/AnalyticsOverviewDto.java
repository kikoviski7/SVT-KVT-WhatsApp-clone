package com.sitapp.backend.dto;

import java.time.Instant;
import java.util.List;

import com.sitapp.backend.model.enums.AnalyticsGranularity;

public record AnalyticsOverviewDto(
		Instant from,
		Instant to,
		AnalyticsGranularity granularity,
		long registeredUsers,
		long activeUsers,
		long textMessages,
		long voiceMessages,
		long totalMessages,
		long groupsCreated,
		List<NamedCountDto> topUsers,
		List<NamedCountDto> topGroups,
		List<PeriodCountDto> messageSeries,
		List<PeriodCountDto> activeUserSeries) {
}
