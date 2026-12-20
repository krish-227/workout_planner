package com.workoutplanner.dashboard.service;

import com.workoutplanner.dashboard.dto.DashboardDtos.*;
import com.workoutplanner.goal.dto.GoalDtos.GoalResponse;
import com.workoutplanner.goal.enums.GoalStatus;
import com.workoutplanner.goal.repository.FitnessGoalRepository;
import com.workoutplanner.goal.service.GoalService;
import com.workoutplanner.notification.repository.NotificationRepository;
import com.workoutplanner.nutrition.dto.NutritionDtos.DailyNutritionResponse;
import com.workoutplanner.nutrition.service.NutritionService;
import com.workoutplanner.schedule.dto.ScheduleDtos.ScheduleResponse;
import com.workoutplanner.schedule.repository.ScheduledWorkoutRepository;
import com.workoutplanner.schedule.service.ScheduleService;
import com.workoutplanner.tracking.dto.SessionDtos.PersonalRecordResponse;
import com.workoutplanner.tracking.entity.WorkoutSession;
import com.workoutplanner.tracking.enums.SessionStatus;
import com.workoutplanner.tracking.repository.WorkoutSessionRepository;
import com.workoutplanner.tracking.service.SessionService;
import com.workoutplanner.user.entity.BodyMetricLog;
import com.workoutplanner.user.entity.UserProfile;
import com.workoutplanner.user.repository.BodyMetricLogRepository;
import com.workoutplanner.user.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final WorkoutSessionRepository sessionRepository;
    private final FitnessGoalRepository goalRepository;
    private final GoalService goalService;
    private final NotificationRepository notificationRepository;
    private final ScheduledWorkoutRepository scheduledWorkoutRepository;
    private final ScheduleService scheduleService;
    private final NutritionService nutritionService;
    private final BodyMetricLogRepository bodyMetricLogRepository;
    private final UserProfileRepository profileRepository;
    private final SessionService sessionService;

    @Transactional
    public DashboardSummaryResponse getSummary(Long userId) {
        ZoneId zone = resolveZone(userId);
        LocalDate today = LocalDate.now(zone);
        LocalDate weekStart = today.with(DayOfWeek.MONDAY);
        Instant weekStartInstant = weekStart.atStartOfDay(zone).toInstant();
        Instant nowInstant = Instant.now();

        List<WorkoutSession> completedAll = sessionRepository
                .findByUserIdAndStatusOrderByCompletedAtDesc(userId, SessionStatus.COMPLETED);

        List<WorkoutSession> weekSessions = sessionRepository
                .findByUserIdAndStatusAndCompletedAtBetweenOrderByCompletedAtAsc(
                        userId, SessionStatus.COMPLETED, weekStartInstant, nowInstant);

        int totalMinutesWeek = weekSessions.stream()
                .mapToInt(s -> s.getDurationSeconds() != null ? s.getDurationSeconds() / 60 : 0)
                .sum();
        int totalCaloriesWeek = weekSessions.stream()
                .mapToInt(s -> s.getCaloriesBurned() != null ? s.getCaloriesBurned() : 0)
                .sum();
        BigDecimal totalVolumeWeek = weekSessions.stream()
                .map(WorkoutSession::getTotalVolumeKg)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        int streak = calculateStreakDays(completedAll, zone, today);

        long activeGoalsCount = goalRepository.countByUserIdAndStatus(userId, GoalStatus.ACTIVE);
        long achievedGoalsCount = goalRepository.countByUserIdAndStatus(userId, GoalStatus.ACHIEVED);
        long unreadCount = notificationRepository.countByUserIdAndReadFalse(userId);

        List<ScheduleResponse> todaysSchedule = scheduledWorkoutRepository
                .findByUserIdAndScheduledDateOrderByScheduledTimeAsc(userId, today)
                .stream().map(scheduleService::toResponse).toList();

        DailyNutritionResponse todaysNutrition = nutritionService.getDailyNutrition(userId, today);

        List<GoalResponse> activeGoals = goalRepository.findByUserIdAndStatus(userId, GoalStatus.ACTIVE)
                .stream().map(goalService::toResponse).toList();

        return new DashboardSummaryResponse(
                completedAll.size(),
                weekSessions.size(),
                streak,
                totalMinutesWeek,
                totalCaloriesWeek,
                totalVolumeWeek,
                activeGoalsCount,
                achievedGoalsCount,
                unreadCount,
                todaysSchedule,
                todaysNutrition,
                activeGoals
        );
    }

    @Transactional(readOnly = true)
    public DashboardAnalyticsResponse getAnalytics(Long userId, int days) {
        int clampedDays = Math.max(7, Math.min(days, 365));
        ZoneId zone = resolveZone(userId);
        LocalDate end = LocalDate.now(zone);
        LocalDate start = end.minusDays(clampedDays - 1L);

        Instant fromInstant = start.atStartOfDay(zone).toInstant();
        Instant toInstant = end.plusDays(1).atStartOfDay(zone).toInstant();

        List<WorkoutSession> sessions = sessionRepository
                .findByUserIdAndStatusAndCompletedAtBetweenOrderByCompletedAtAsc(
                        userId, SessionStatus.COMPLETED, fromInstant, toInstant);

        Map<LocalDate, List<WorkoutSession>> byDate = new HashMap<>();
        for (WorkoutSession s : sessions) {
            if (s.getCompletedAt() != null) {
                LocalDate d = s.getCompletedAt().atZone(zone).toLocalDate();
                byDate.computeIfAbsent(d, k -> new ArrayList<>()).add(s);
            }
        }

        List<DailyActivityPoint> activitySeries = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            List<WorkoutSession> dayList = byDate.getOrDefault(d, List.of());
            int mins = dayList.stream().mapToInt(s -> s.getDurationSeconds() != null ? s.getDurationSeconds() / 60 : 0).sum();
            int cals = dayList.stream().mapToInt(s -> s.getCaloriesBurned() != null ? s.getCaloriesBurned() : 0).sum();
            BigDecimal vol = dayList.stream().map(WorkoutSession::getTotalVolumeKg).reduce(BigDecimal.ZERO, BigDecimal::add);
            activitySeries.add(new DailyActivityPoint(d, dayList.size(), mins, cals, vol));
        }

        List<WeightPoint> weightSeries = bodyMetricLogRepository
                .findByUserIdAndRecordedDateBetweenOrderByRecordedDateAsc(userId, start, end)
                .stream()
                .map((BodyMetricLog m) -> new WeightPoint(m.getRecordedDate(), m.getWeightKg()))
                .toList();

        List<PersonalRecordResponse> prs = sessionService.getPersonalRecords(userId)
                .stream().limit(10).toList();

        return new DashboardAnalyticsResponse(clampedDays, activitySeries, weightSeries, prs);
    }

    private int calculateStreakDays(List<WorkoutSession> completedSessions, ZoneId zone, LocalDate today) {
        Set<LocalDate> workoutDates = new HashSet<>();
        for (WorkoutSession s : completedSessions) {
            if (s.getCompletedAt() != null) {
                workoutDates.add(s.getCompletedAt().atZone(zone).toLocalDate());
            }
        }
        int streak = 0;
        LocalDate cursor = workoutDates.contains(today) ? today : today.minusDays(1);
        while (workoutDates.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    private ZoneId resolveZone(Long userId) {
        return profileRepository.findByUserId(userId)
                .map(UserProfile::getTimezone)
                .map(tz -> {
                    try {
                        return ZoneId.of(tz);
                    } catch (Exception e) {
                        return ZoneId.of("UTC");
                    }
                })
                .orElse(ZoneId.of("UTC"));
    }
}
