package com.sitapp.backend.controller;

import java.time.Instant;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sitapp.backend.dto.AnalyticsOverviewDto;
import com.sitapp.backend.model.entity.User;
import com.sitapp.backend.model.enums.AnalyticsGranularity;
import com.sitapp.backend.security.CurrentUserResolver;
import com.sitapp.backend.service.AnalyticsService;

@RestController
@RequestMapping("/api/admin/analytics")
public class AdminAnalyticsController {

	private final AnalyticsService analyticsService;
	private final CurrentUserResolver currentUserResolver;

	public AdminAnalyticsController(AnalyticsService analyticsService, CurrentUserResolver currentUserResolver) {
		this.analyticsService = analyticsService;
		this.currentUserResolver = currentUserResolver;
	}

	@GetMapping
	public AnalyticsOverviewDto overview(
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
			@RequestParam(defaultValue = "DAY") AnalyticsGranularity granularity) {
		User admin = currentUserResolver.requireCurrentUser();
		return analyticsService.overview(admin, from, to, granularity);
	}
}
