package com.marketplace.service;

import com.marketplace.dto.AdminDashboardResponse;

import java.time.Instant;

public interface AdminDashboardService {
	AdminDashboardResponse getDashboard(Long actorUserId, com.marketplace.enums.Role actorRole,
			Instant from, Instant to, String granularity);
}
