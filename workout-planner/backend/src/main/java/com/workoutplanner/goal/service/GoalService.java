package com.workoutplanner.goal.service;

import com.workoutplanner.auth.entity.User;
import com.workoutplanner.auth.repository.UserRepository;
import com.workoutplanner.common.enums.GoalType;
import com.workoutplanner.common.exception.ResourceNotFoundException;
import com.workoutplanner.exercise.entity.Exercise;
import com.workoutplanner.exercise.repository.ExerciseRepository;
import com.workoutplanner.goal.dto.GoalDtos.*;
import com.workoutplanner.goal.entity.FitnessGoal;
import com.workoutplanner.goal.enums.GoalStatus;
import com.workoutplanner.goal.enums.GoalUnit;
import com.workoutplanner.goal.repository.FitnessGoalRepository;
import com.workoutplanner.user.event.BodyWeightUpdatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class GoalService {

    private final FitnessGoalRepository goalRepository;
    private final UserRepository userRepository;
    private final ExerciseRepository exerciseRepository;

    @Transactional(readOnly = true)
    public List<GoalResponse> getGoals(Long userId) {
        return goalRepository.findByUserIdOrderByStatusAscCreatedAtDesc(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public GoalResponse createGoal(Long userId, CreateGoalRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Exercise exercise = null;
        if (request.targetExerciseId() != null) {
            exercise = exerciseRepository.findById(request.targetExerciseId())
                    .orElseThrow(() -> new ResourceNotFoundException("Exercise not found"));
        }

        BigDecimal current = request.currentValue() != null ? request.currentValue() : request.startValue();
        FitnessGoal goal = FitnessGoal.builder()
                .user(user)
                .goalType(request.goalType())
                .title(request.title().trim())
                .targetExercise(exercise)
                .startValue(request.startValue())
                .currentValue(current)
                .targetValue(request.targetValue())
                .unit(request.unit())
                .startDate(request.startDate() != null ? request.startDate() : LocalDate.now())
                .targetDate(request.targetDate())
                .status(GoalStatus.ACTIVE)
                .build();

        evaluateGoalAchievement(goal);
        return toResponse(goalRepository.save(goal));
    }

    @Transactional
    public GoalResponse updateGoal(Long userId, Long goalId, UpdateGoalRequest request) {
        FitnessGoal goal = goalRepository.findByIdAndUserId(goalId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Goal not found"));

        if (request.title() != null && !request.title().isBlank()) goal.setTitle(request.title().trim());
        if (request.targetValue() != null) goal.setTargetValue(request.targetValue());
        if (request.currentValue() != null) goal.setCurrentValue(request.currentValue());
        if (request.targetDate() != null) goal.setTargetDate(request.targetDate());
        if (request.status() != null) goal.setStatus(request.status());

        evaluateGoalAchievement(goal);
        return toResponse(goalRepository.save(goal));
    }

    @Transactional
    public GoalResponse updateProgress(Long userId, Long goalId, BigDecimal currentValue) {
        FitnessGoal goal = goalRepository.findByIdAndUserId(goalId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Goal not found"));
        goal.setCurrentValue(currentValue);
        evaluateGoalAchievement(goal);
        return toResponse(goalRepository.save(goal));
    }

    @Transactional
    public void deleteGoal(Long userId, Long goalId) {
        FitnessGoal goal = goalRepository.findByIdAndUserId(goalId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Goal not found"));
        goalRepository.delete(goal);
    }

    @EventListener
    @Transactional
    public void onBodyWeightUpdated(BodyWeightUpdatedEvent event) {
        List<FitnessGoal> activeGoals = goalRepository.findByUserIdAndStatus(event.userId(), GoalStatus.ACTIVE);
        for (FitnessGoal goal : activeGoals) {
            if ((goal.getGoalType() == GoalType.WEIGHT_LOSS || goal.getGoalType() == GoalType.MUSCLE_GAIN)
                    && goal.getUnit() == GoalUnit.KG) {
                goal.setCurrentValue(event.weightKg());
                evaluateGoalAchievement(goal);
                goalRepository.save(goal);
            }
        }
    }

    public void evaluateGoalAchievement(FitnessGoal goal) {
        if (goal.getStatus() != GoalStatus.ACTIVE) {
            return;
        }
        boolean decreasing = goal.getTargetValue().compareTo(goal.getStartValue()) < 0;
        boolean reached = decreasing
                ? goal.getCurrentValue().compareTo(goal.getTargetValue()) <= 0
                : goal.getCurrentValue().compareTo(goal.getTargetValue()) >= 0;

        if (reached) {
            goal.setStatus(GoalStatus.ACHIEVED);
            goal.setAchievedAt(Instant.now());
        }
    }

    public double calculateProgressPercent(FitnessGoal g) {
        BigDecimal totalDelta = g.getTargetValue().subtract(g.getStartValue()).abs();
        if (totalDelta.compareTo(BigDecimal.ZERO) == 0) {
            return g.getStatus() == GoalStatus.ACHIEVED ? 100.0 : 0.0;
        }
        boolean decreasing = g.getTargetValue().compareTo(g.getStartValue()) < 0;
        BigDecimal achievedDelta = decreasing
                ? g.getStartValue().subtract(g.getCurrentValue())
                : g.getCurrentValue().subtract(g.getStartValue());
        if (achievedDelta.compareTo(BigDecimal.ZERO) <= 0) {
            return 0.0;
        }
        double pct = achievedDelta
                .divide(totalDelta, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .doubleValue();
        return Math.min(100.0, Math.round(pct * 10.0) / 10.0);
    }

    public GoalResponse toResponse(FitnessGoal g) {
        return new GoalResponse(
                g.getId(),
                g.getGoalType(),
                g.getTitle(),
                g.getTargetExercise() != null ? g.getTargetExercise().getId() : null,
                g.getTargetExercise() != null ? g.getTargetExercise().getName() : null,
                g.getStartValue(),
                g.getCurrentValue(),
                g.getTargetValue(),
                g.getUnit(),
                calculateProgressPercent(g),
                g.getStartDate(),
                g.getTargetDate(),
                g.getStatus(),
                g.getAchievedAt()
        );
    }
}
