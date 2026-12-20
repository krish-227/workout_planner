package com.workoutplanner.plan.service;

import com.workoutplanner.auth.entity.User;
import com.workoutplanner.auth.repository.UserRepository;
import com.workoutplanner.common.enums.FitnessLevel;
import com.workoutplanner.common.enums.GoalType;
import com.workoutplanner.common.exception.BadRequestException;
import com.workoutplanner.common.exception.ResourceNotFoundException;
import com.workoutplanner.plan.dto.PlanDtos.*;
import com.workoutplanner.plan.entity.WorkoutPlan;
import com.workoutplanner.plan.entity.WorkoutPlanDay;
import com.workoutplanner.plan.entity.WorkoutPlanExercise;
import com.workoutplanner.plan.repository.WorkoutPlanRepository;
import com.workoutplanner.schedule.entity.ScheduledWorkout;
import com.workoutplanner.schedule.enums.RecurrenceType;
import com.workoutplanner.schedule.enums.ScheduleStatus;
import com.workoutplanner.schedule.repository.ScheduledWorkoutRepository;
import com.workoutplanner.user.entity.UserProfile;
import com.workoutplanner.user.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PlanService {

    private final WorkoutPlanRepository planRepository;
    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final ScheduledWorkoutRepository scheduledWorkoutRepository;

    @Transactional(readOnly = true)
    public List<PlanSummaryResponse> getTemplates(GoalType goalType, FitnessLevel difficulty, Long categoryId) {
        return planRepository.findTemplates(goalType, difficulty, categoryId)
                .stream()
                .map(this::toSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PlanSummaryResponse> recommendPlans(Long userId, RecommendPlanRequest request) {
        UserProfile profile = userProfileRepository.findByUserId(userId).orElse(null);

        GoalType targetGoal = request != null && request.goalType() != null
                ? request.goalType()
                : (profile != null ? profile.getPrimaryGoal() : GoalType.GENERAL_FITNESS);

        FitnessLevel targetLevel = request != null && request.fitnessLevel() != null
                ? request.fitnessLevel()
                : (profile != null ? profile.getFitnessLevel() : FitnessLevel.BEGINNER);

        Integer preferredDays = request != null ? request.daysPerWeek() : null;

        List<WorkoutPlan> allTemplates = planRepository.findTemplates(null, null, null);
        return allTemplates.stream()
                .sorted(Comparator.comparingInt((WorkoutPlan p) -> scorePlan(p, targetGoal, targetLevel, preferredDays)).reversed())
                .map(this::toSummary)
                .toList();
    }

    @Transactional
    public PlanDetailResponse enrollInTemplate(Long userId, Long templateId, EnrollPlanRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        WorkoutPlan template = planRepository.findById(templateId)
                .filter(p -> p.isTemplate() && p.isActive())
                .orElseThrow(() -> new ResourceNotFoundException("Plan template not found"));

        WorkoutPlan userPlan = WorkoutPlan.builder()
                .user(user)
                .sourceTemplate(template)
                .category(template.getCategory())
                .title(template.getTitle())
                .description(template.getDescription())
                .goalType(template.getGoalType())
                .difficultyLevel(template.getDifficultyLevel())
                .durationWeeks(template.getDurationWeeks())
                .daysPerWeek(template.getDaysPerWeek())
                .template(false)
                .active(true)
                .coverImageUrl(template.getCoverImageUrl())
                .build();

        for (WorkoutPlanDay srcDay : template.getDays()) {
            WorkoutPlanDay dayCopy = WorkoutPlanDay.builder()
                    .plan(userPlan)
                    .dayNumber(srcDay.getDayNumber())
                    .title(srcDay.getTitle())
                    .focusArea(srcDay.getFocusArea())
                    .restDay(srcDay.isRestDay())
                    .estimatedMinutes(srcDay.getEstimatedMinutes())
                    .build();
            for (WorkoutPlanExercise srcEx : srcDay.getExercises()) {
                WorkoutPlanExercise exCopy = WorkoutPlanExercise.builder()
                        .planDay(dayCopy)
                        .exercise(srcEx.getExercise())
                        .orderIndex(srcEx.getOrderIndex())
                        .targetSets(srcEx.getTargetSets())
                        .targetReps(srcEx.getTargetReps())
                        .targetDurationSec(srcEx.getTargetDurationSec())
                        .restSeconds(srcEx.getRestSeconds())
                        .notes(srcEx.getNotes())
                        .build();
                dayCopy.getExercises().add(exCopy);
            }
            userPlan.getDays().add(dayCopy);
        }

        userPlan = planRepository.save(userPlan);

        if (request != null && request.autoSchedule()) {
            LocalDate startDate = request.startDate() != null ? request.startDate() : LocalDate.now();
            UUID groupId = UUID.randomUUID();
            List<WorkoutPlanDay> trainingDays = userPlan.getDays().stream()
                    .filter(d -> !d.isRestDay())
                    .toList();
            for (int week = 0; week < Math.min(userPlan.getDurationWeeks(), 4); week++) {
                for (WorkoutPlanDay day : trainingDays) {
                    LocalDate date = startDate.plusWeeks(week).plusDays(day.getDayNumber() - 1L);
                    ScheduledWorkout sw = ScheduledWorkout.builder()
                            .user(user)
                            .planDay(day)
                            .title(userPlan.getTitle() + " - " + day.getTitle())
                            .scheduledDate(date)
                            .scheduledTime(request.preferredTime())
                            .recurrenceType(RecurrenceType.NONE)
                            .recurrenceGroupId(groupId)
                            .status(ScheduleStatus.SCHEDULED)
                            .build();
                    scheduledWorkoutRepository.save(sw);
                }
            }
        }

        return toDetail(userPlan);
    }

    @Transactional(readOnly = true)
    public List<PlanSummaryResponse> getMyPlans(Long userId) {
        return planRepository.findByUserIdAndTemplateFalseAndActiveTrueOrderByUpdatedAtDesc(userId)
                .stream()
                .map(this::toSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public PlanDetailResponse getPlanDetail(Long userId, Long planId) {
        WorkoutPlan plan = planRepository.findById(planId)
                .orElseThrow(() -> new ResourceNotFoundException("Workout plan not found"));

        if (!plan.isTemplate() && (plan.getUser() == null || !plan.getUser().getId().equals(userId))) {
            throw new BadRequestException("You do not have access to this plan");
        }
        return toDetail(plan);
    }

    @Transactional
    public void deactivateMyPlan(Long userId, Long planId) {
        WorkoutPlan plan = planRepository.findByIdAndUserId(planId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Workout plan not found"));
        plan.setActive(false);
        planRepository.save(plan);
    }

    private int scorePlan(WorkoutPlan p, GoalType goal, FitnessLevel level, Integer days) {
        int score = 0;
        if (p.getGoalType() == goal) score += 50;
        if (p.getDifficultyLevel() == level) score += 30;
        if (days != null && p.getDaysPerWeek().equals(days)) score += 20;
        return score;
    }

    public PlanSummaryResponse toSummary(WorkoutPlan p) {
        return new PlanSummaryResponse(
                p.getId(),
                p.getCategory().getId(),
                p.getCategory().getName(),
                p.getTitle(),
                p.getDescription(),
                p.getGoalType(),
                p.getDifficultyLevel(),
                p.getDurationWeeks(),
                p.getDaysPerWeek(),
                p.isTemplate(),
                p.getCoverImageUrl(),
                p.getDays().size()
        );
    }

    public PlanDetailResponse toDetail(WorkoutPlan p) {
        List<PlanDayDto> dayDtos = p.getDays().stream()
                .map(d -> new PlanDayDto(
                        d.getId(),
                        d.getDayNumber(),
                        d.getTitle(),
                        d.getFocusArea(),
                        d.isRestDay(),
                        d.getEstimatedMinutes(),
                        d.getExercises().stream().map(e -> new PlanExerciseDto(
                                e.getId(),
                                e.getExercise().getId(),
                                e.getExercise().getName(),
                                e.getExercise().getPrimaryMuscle(),
                                e.getExercise().getTrackingType(),
                                e.getExercise().getImageUrl(),
                                e.getOrderIndex(),
                                e.getTargetSets(),
                                e.getTargetReps(),
                                e.getTargetDurationSec(),
                                e.getRestSeconds(),
                                e.getNotes()
                        )).toList()
                )).toList();

        return new PlanDetailResponse(
                p.getId(),
                p.getSourceTemplate() != null ? p.getSourceTemplate().getId() : null,
                p.getCategory().getId(),
                p.getCategory().getName(),
                p.getTitle(),
                p.getDescription(),
                p.getGoalType(),
                p.getDifficultyLevel(),
                p.getDurationWeeks(),
                p.getDaysPerWeek(),
                p.isTemplate(),
                p.getCoverImageUrl(),
                dayDtos
        );
    }
}
