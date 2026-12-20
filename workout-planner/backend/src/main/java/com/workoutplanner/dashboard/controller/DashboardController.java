package com.workoutplanner.dashboard.controller;

import com.workoutplanner.dashboard.dto.DashboardDtos.*;
import com.workoutplanner.dashboard.service.DashboardService;
import com.workoutplanner.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
@Tag(name = "Progress Dashboard", description = "Aggregated fitness KPIs, streaks, and progress analytics")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/summary")
    @Operation(summary = "Get progress dashboard summary (stats, today's schedule, nutrition, active goals)")
    public DashboardSummaryResponse getSummary() {
        return dashboardService.getSummary(SecurityUtils.currentUserId());
    }

    @GetMapping("/analytics")
    @Operation(summary = "Get daily activity, volume, weight progression, and personal records")
    public DashboardAnalyticsResponse getAnalytics(@RequestParam(defaultValue = "30") int days) {
        return dashboardService.getAnalytics(SecurityUtils.currentUserId(), days);
    }
}
