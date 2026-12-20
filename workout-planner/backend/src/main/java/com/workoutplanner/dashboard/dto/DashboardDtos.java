package com.workoutplanner.dashboard.dto;

import com.workoutplanner.goal.dto.GoalDtos.GoalResponse;
import com.workoutplanner.nutrition.dto.NutritionDtos.DailyNutritionResponse;
import com.workoutplanner.schedule.dto.ScheduleDtos.ScheduleResponse;
import com.workoutplanner.tracking.dto.SessionDtos.PersonalRecordResponse;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class DashboardDtos {
    private DashboardDtos() {
    }

    public record DashboardSummaryResponse(
            long totalCompletedSessions,
            long sessionsThisWeek,
            int currentStreakDays,
            int totalMinutesThisWeek,
            int totalCaloriesBurnedThisWeek,
            BigDecimal totalVolumeKgThisWeek,
            long activeGoalsCount,
            long achievedGoalsCount,
            long unreadNotificationsCount,
            List<ScheduleResponse> todaysSchedule,
            DailyNutritionResponse todaysNutrition,
            List<GoalResponse> activeGoals
    ) {}

    public record DailyActivityPoint(
            LocalDate date,
            int sessionsCompleted,
            int durationMinutes,
            int caloriesBurned,
            BigDecimal volumeKg
    ) {}

    public record WeightPoint(
            LocalDate date,
            BigDecimal weightKg
    ) {}

    public record DashboardAnalyticsResponse(
            int rangeDays,
            List<DailyActivityPoint> activitySeries,
            List<WeightPoint> weightSeries,
            List<PersonalRecordResponse> recentPersonalRecords
    ) {}
}
