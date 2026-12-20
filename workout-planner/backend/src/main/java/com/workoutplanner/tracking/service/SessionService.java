package com.workoutplanner.tracking.service;

import com.workoutplanner.auth.entity.User;
import com.workoutplanner.auth.repository.UserRepository;
import com.workoutplanner.common.dto.PageResponse;
import com.workoutplanner.common.exception.BadRequestException;
import com.workoutplanner.common.exception.ResourceNotFoundException;
import com.workoutplanner.exercise.entity.Exercise;
import com.workoutplanner.exercise.repository.ExerciseRepository;
import com.workoutplanner.goal.entity.FitnessGoal;
import com.workoutplanner.goal.enums.GoalStatus;
import com.workoutplanner.goal.enums.GoalUnit;
import com.workoutplanner.goal.repository.FitnessGoalRepository;
import com.workoutplanner.goal.service.GoalService;
import com.workoutplanner.notification.enums.NotificationType;
import com.workoutplanner.notification.event.CreateNotificationEvent;
import com.workoutplanner.plan.entity.WorkoutPlanDay;
import com.workoutplanner.plan.entity.WorkoutPlanExercise;
import com.workoutplanner.plan.repository.WorkoutPlanDayRepository;
import com.workoutplanner.schedule.entity.ScheduledWorkout;
import com.workoutplanner.schedule.enums.ScheduleStatus;
import com.workoutplanner.schedule.repository.ScheduledWorkoutRepository;
import com.workoutplanner.tracking.dto.SessionDtos.*;
import com.workoutplanner.tracking.entity.*;
import com.workoutplanner.tracking.enums.SessionStatus;
import com.workoutplanner.tracking.repository.PersonalRecordRepository;
import com.workoutplanner.tracking.repository.WorkoutSessionRepository;
import com.workoutplanner.workout.entity.Workout;
import com.workoutplanner.workout.entity.WorkoutExercise;
import com.workoutplanner.workout.repository.WorkoutRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SessionService {

    private final WorkoutSessionRepository sessionRepository;
    private final PersonalRecordRepository personalRecordRepository;
    private final UserRepository userRepository;
    private final WorkoutRepository workoutRepository;
    private final WorkoutPlanDayRepository planDayRepository;
    private final ScheduledWorkoutRepository scheduledWorkoutRepository;
    private final ExerciseRepository exerciseRepository;
    private final FitnessGoalRepository goalRepository;
    private final GoalService goalService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public SessionDetailResponse startSession(Long userId, StartSessionRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        ScheduledWorkout scheduled = null;
        if (request.scheduledWorkoutId() != null) {
            scheduled = scheduledWorkoutRepository.findByIdAndUserId(request.scheduledWorkoutId(), userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Scheduled workout not found"));
        }

        Workout workout = null;
        Long workoutId = request.workoutId() != null ? request.workoutId()
                : (scheduled != null && scheduled.getWorkout() != null ? scheduled.getWorkout().getId() : null);
        if (workoutId != null) {
            workout = workoutRepository.findByIdAndUserIdAndArchivedFalse(workoutId, userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Workout not found"));
        }

        WorkoutPlanDay planDay = null;
        Long planDayId = request.planDayId() != null ? request.planDayId()
                : (scheduled != null && scheduled.getPlanDay() != null ? scheduled.getPlanDay().getId() : null);
        if (planDayId != null) {
            planDay = planDayRepository.findById(planDayId)
                    .orElseThrow(() -> new ResourceNotFoundException("Plan day not found"));
        }

        String title = request.title();
        if (title == null || title.isBlank()) {
            if (scheduled != null) title = scheduled.getTitle();
            else if (workout != null) title = workout.getName();
            else if (planDay != null) title = planDay.getTitle();
            else title = "Quick Workout Session";
        }

        WorkoutSession session = WorkoutSession.builder()
                .user(user)
                .workout(workout)
                .planDay(planDay)
                .scheduledWorkout(scheduled)
                .title(title.trim())
                .startedAt(Instant.now())
                .status(SessionStatus.IN_PROGRESS)
                .build();

        if (workout != null) {
            for (WorkoutExercise we : workout.getExercises()) {
                session.getExercises().add(SessionExercise.builder()
                        .session(session)
                        .exercise(we.getExercise())
                        .orderIndex(we.getOrderIndex())
                        .notes(we.getNotes())
                        .build());
            }
        } else if (planDay != null) {
            for (WorkoutPlanExercise pe : planDay.getExercises()) {
                session.getExercises().add(SessionExercise.builder()
                        .session(session)
                        .exercise(pe.getExercise())
                        .orderIndex(pe.getOrderIndex())
                        .notes(pe.getNotes())
                        .build());
            }
        }

        return toDetail(sessionRepository.save(session));
    }

    @Transactional
    public SessionDetailResponse addExercise(Long userId, Long sessionId, AddSessionExerciseRequest request) {
        WorkoutSession session = getOwnedInProgressSession(userId, sessionId);
        Exercise exercise = exerciseRepository.findById(request.exerciseId())
                .orElseThrow(() -> new ResourceNotFoundException("Exercise not found"));

        int nextOrder = session.getExercises().stream()
                .mapToInt(SessionExercise::getOrderIndex)
                .max()
                .orElse(0) + 1;

        session.getExercises().add(SessionExercise.builder()
                .session(session)
                .exercise(exercise)
                .orderIndex(nextOrder)
                .notes(request.notes())
                .build());

        return toDetail(sessionRepository.save(session));
    }

    @Transactional
    public SessionDetailResponse logSet(Long userId, Long sessionId, Long sessionExerciseId, LogSetRequest request) {
        WorkoutSession session = getOwnedInProgressSession(userId, sessionId);
        SessionExercise se = session.getExercises().stream()
                .filter(e -> e.getId().equals(sessionExerciseId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Session exercise not found"));

        int nextSetNumber = request.setNumber() != null
                ? request.setNumber()
                : se.getSets().stream().mapToInt(ExerciseSet::getSetNumber).max().orElse(0) + 1;

        ExerciseSet set = ExerciseSet.builder()
                .sessionExercise(se)
                .setNumber(nextSetNumber)
                .repsCompleted(request.repsCompleted())
                .weightKg(request.weightKg())
                .durationSeconds(request.durationSeconds())
                .distanceMeters(request.distanceMeters())
                .restSecondsTaken(request.restSecondsTaken())
                .warmup(Boolean.TRUE.equals(request.warmup()))
                .completed(request.completed() == null || request.completed())
                .build();

        se.getSets().add(set);
        return toDetail(sessionRepository.save(session));
    }

    @Transactional
    public SessionDetailResponse updateSet(Long userId, Long sessionId, Long setId, LogSetRequest request) {
        WorkoutSession session = getOwnedInProgressSession(userId, sessionId);
        ExerciseSet set = findSetInSession(session, setId);

        if (request.setNumber() != null) set.setSetNumber(request.setNumber());
        if (request.repsCompleted() != null) set.setRepsCompleted(request.repsCompleted());
        if (request.weightKg() != null) set.setWeightKg(request.weightKg());
        if (request.durationSeconds() != null) set.setDurationSeconds(request.durationSeconds());
        if (request.distanceMeters() != null) set.setDistanceMeters(request.distanceMeters());
        if (request.restSecondsTaken() != null) set.setRestSecondsTaken(request.restSecondsTaken());
        if (request.warmup() != null) set.setWarmup(request.warmup());
        if (request.completed() != null) set.setCompleted(request.completed());

        return toDetail(sessionRepository.save(session));
    }

    @Transactional
    public SessionDetailResponse deleteSet(Long userId, Long sessionId, Long setId) {
        WorkoutSession session = getOwnedInProgressSession(userId, sessionId);
        for (SessionExercise se : session.getExercises()) {
            if (se.getSets().removeIf(s -> s.getId().equals(setId))) {
                return toDetail(sessionRepository.save(session));
            }
        }
        throw new ResourceNotFoundException("Exercise set not found");
    }

    @Transactional
    public SessionDetailResponse completeSession(Long userId, Long sessionId, CompleteSessionRequest request) {
        WorkoutSession session = getOwnedInProgressSession(userId, sessionId);
        Instant now = Instant.now();
        session.setCompletedAt(now);

        int durationSec = (request != null && request.durationSecondsOverride() != null)
                ? request.durationSecondsOverride()
                : (int) Math.max(60, Duration.between(session.getStartedAt(), now).getSeconds());
        session.setDurationSeconds(durationSec);

        if (request != null) {
            session.setFeelingRating(request.feelingRating());
            session.setNotes(request.notes());
        }

        BigDecimal totalVolume = BigDecimal.ZERO;
        double estimatedCalories = 0.0;

        for (SessionExercise se : session.getExercises()) {
            Exercise exercise = se.getExercise();
            BigDecimal exBestWeight = null;
            BigDecimal exBest1Rm = null;
            Integer exBestReps = null;
            Integer exBestDuration = null;
            int completedSetsCount = 0;

            for (ExerciseSet set : se.getSets()) {
                if (!set.isCompleted() || set.isWarmup()) continue;
                completedSetsCount++;

                if (set.getWeightKg() != null && set.getRepsCompleted() != null) {
                    totalVolume = totalVolume.add(set.getWeightKg().multiply(BigDecimal.valueOf(set.getRepsCompleted())));

                    if (exBestWeight == null || set.getWeightKg().compareTo(exBestWeight) > 0) {
                        exBestWeight = set.getWeightKg();
                    }
                    BigDecimal epley = set.getWeightKg()
                            .multiply(BigDecimal.ONE.add(
                                    BigDecimal.valueOf(set.getRepsCompleted())
                                            .divide(BigDecimal.valueOf(30), 4, RoundingMode.HALF_UP)))
                            .setScale(2, RoundingMode.HALF_UP);
                    if (exBest1Rm == null || epley.compareTo(exBest1Rm) > 0) {
                        exBest1Rm = epley;
                    }
                }
                if (set.getRepsCompleted() != null && (exBestReps == null || set.getRepsCompleted() > exBestReps)) {
                    exBestReps = set.getRepsCompleted();
                }
                if (set.getDurationSeconds() != null && (exBestDuration == null || set.getDurationSeconds() > exBestDuration)) {
                    exBestDuration = set.getDurationSeconds();
                }
            }

            if (exercise.getCaloriesPerMin() != null && completedSetsCount > 0) {
                double mins = exBestDuration != null ? (exBestDuration * completedSetsCount) / 60.0 : completedSetsCount * 1.5;
                estimatedCalories += exercise.getCaloriesPerMin().doubleValue() * mins;
            }

            updatePersonalRecordAndGoals(session, exercise, exBestWeight, exBest1Rm, exBestReps, exBestDuration);
        }

        if (estimatedCalories == 0.0) {
            estimatedCalories = (durationSec / 60.0) * 6.0;
        }

        session.setTotalVolumeKg(totalVolume.setScale(2, RoundingMode.HALF_UP));
        session.setCaloriesBurned((int) Math.round(estimatedCalories));
        session.setStatus(SessionStatus.COMPLETED);

        if (session.getScheduledWorkout() != null) {
            ScheduledWorkout sw = session.getScheduledWorkout();
            sw.setStatus(ScheduleStatus.COMPLETED);
            scheduledWorkoutRepository.save(sw);
        }

        syncSessionGoals(userId);

        return toDetail(sessionRepository.save(session));
    }

    @Transactional(readOnly = true)
    public PageResponse<SessionSummaryResponse> getHistory(Long userId, Pageable pageable) {
        return PageResponse.from(sessionRepository.findByUserIdOrderByStartedAtDesc(userId, pageable)
                .map(this::toSummary));
    }

    @Transactional(readOnly = true)
    public SessionDetailResponse getSession(Long userId, Long sessionId) {
        WorkoutSession session = sessionRepository.findByIdAndUserId(sessionId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Workout session not found"));
        return toDetail(session);
    }

    @Transactional(readOnly = true)
    public List<PersonalRecordResponse> getPersonalRecords(Long userId) {
        return personalRecordRepository.findByUserIdOrderByAchievedAtDesc(userId).stream()
                .map(pr -> new PersonalRecordResponse(
                        pr.getId(),
                        pr.getExercise().getId(),
                        pr.getExercise().getName(),
                        pr.getMaxWeightKg(),
                        pr.getEstimated1rmKg(),
                        pr.getMaxReps(),
                        pr.getBestDurationSec(),
                        pr.getAchievedAt()
                )).toList();
    }

    private void updatePersonalRecordAndGoals(WorkoutSession session, Exercise exercise,
                                              BigDecimal bestWeight, BigDecimal best1Rm,
                                              Integer bestReps, Integer bestDuration) {
        if (bestWeight == null && bestReps == null && bestDuration == null) return;

        Long userId = session.getUser().getId();
        PersonalRecord pr = personalRecordRepository.findByUserIdAndExerciseId(userId, exercise.getId())
                .orElseGet(() -> PersonalRecord.builder().user(session.getUser()).exercise(exercise).build());

        boolean broken = false;
        if (bestWeight != null && (pr.getMaxWeightKg() == null || bestWeight.compareTo(pr.getMaxWeightKg()) > 0)) {
            pr.setMaxWeightKg(bestWeight);
            broken = true;
        }
        if (best1Rm != null && (pr.getEstimated1rmKg() == null || best1Rm.compareTo(pr.getEstimated1rmKg()) > 0)) {
            pr.setEstimated1rmKg(best1Rm);
            broken = true;
        }
        if (bestReps != null && (pr.getMaxReps() == null || bestReps > pr.getMaxReps())) {
            pr.setMaxReps(bestReps);
            broken = true;
        }
        if (bestDuration != null && (pr.getBestDurationSec() == null || bestDuration > pr.getBestDurationSec())) {
            pr.setBestDurationSec(bestDuration);
            broken = true;
        }

        if (broken) {
            pr.setAchievedSession(session);
            pr.setAchievedAt(Instant.now());
            personalRecordRepository.save(pr);
            eventPublisher.publishEvent(new CreateNotificationEvent(
                    userId,
                    NotificationType.PR_BROKEN,
                    "New Personal Record: " + exercise.getName(),
                    "You set a new personal record in " + exercise.getName() + "!",
                    "/sessions/" + session.getId()
            ));
        }

        // Sync exercise-specific strength/endurance goals
        List<FitnessGoal> activeGoals = goalRepository.findByUserIdAndStatus(userId, GoalStatus.ACTIVE);
        for (FitnessGoal goal : activeGoals) {
            if (goal.getTargetExercise() != null && goal.getTargetExercise().getId().equals(exercise.getId())) {
                BigDecimal candidate = switch (goal.getUnit()) {
                    case KG -> bestWeight;
                    case REPS -> bestReps != null ? BigDecimal.valueOf(bestReps) : null;
                    case MINUTES -> bestDuration != null
                            ? BigDecimal.valueOf(bestDuration).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP)
                            : null;
                    default -> null;
                };
                if (candidate != null && candidate.compareTo(goal.getCurrentValue()) > 0) {
                    goal.setCurrentValue(candidate);
                    goalService.evaluateGoalAchievement(goal);
                    goalRepository.save(goal);
                    if (goal.getStatus() == GoalStatus.ACHIEVED) {
                        eventPublisher.publishEvent(new CreateNotificationEvent(
                                userId,
                                NotificationType.GOAL_ACHIEVED,
                                "Goal Achieved: " + goal.getTitle(),
                                "Congratulations! You reached your fitness goal.",
                                "/goals"
                        ));
                    }
                }
            }
        }
    }

    private void syncSessionGoals(Long userId) {
        List<FitnessGoal> activeGoals = goalRepository.findByUserIdAndStatus(userId, GoalStatus.ACTIVE);
        for (FitnessGoal goal : activeGoals) {
            if (goal.getUnit() == GoalUnit.SESSIONS) {
                goal.setCurrentValue(goal.getCurrentValue().add(BigDecimal.ONE));
                goalService.evaluateGoalAchievement(goal);
                goalRepository.save(goal);
                if (goal.getStatus() == GoalStatus.ACHIEVED) {
                    eventPublisher.publishEvent(new CreateNotificationEvent(
                            userId,
                            NotificationType.GOAL_ACHIEVED,
                            "Goal Achieved: " + goal.getTitle(),
                            "You completed your session target!",
                            "/goals"
                    ));
                }
            }
        }
    }

    private WorkoutSession getOwnedInProgressSession(Long userId, Long sessionId) {
        WorkoutSession session = sessionRepository.findByIdAndUserId(sessionId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Workout session not found"));
        if (session.getStatus() != SessionStatus.IN_PROGRESS) {
            throw new BadRequestException("Session is already " + session.getStatus());
        }
        return session;
    }

    private ExerciseSet findSetInSession(WorkoutSession session, Long setId) {
        return session.getExercises().stream()
                .flatMap(se -> se.getSets().stream())
                .filter(s -> s.getId().equals(setId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Exercise set not found"));
    }

    private SessionSummaryResponse toSummary(WorkoutSession s) {
        return new SessionSummaryResponse(
                s.getId(), s.getTitle(), s.getStatus(), s.getStartedAt(), s.getCompletedAt(),
                s.getDurationSeconds(), s.getTotalVolumeKg(), s.getCaloriesBurned(),
                s.getFeelingRating(), s.getExercises().size()
        );
    }

    private SessionDetailResponse toDetail(WorkoutSession s) {
        List<SessionExerciseResponse> exerciseResponses = s.getExercises().stream()
                .map(se -> new SessionExerciseResponse(
                        se.getId(),
                        se.getExercise().getId(),
                        se.getExercise().getName(),
                        se.getExercise().getPrimaryMuscle(),
                        se.getExercise().getTrackingType(),
                        se.getOrderIndex(),
                        se.getNotes(),
                        se.getSets().stream().map(set -> new ExerciseSetResponse(
                                set.getId(), set.getSetNumber(), set.getRepsCompleted(),
                                set.getWeightKg(), set.getDurationSeconds(), set.getDistanceMeters(),
                                set.getRestSecondsTaken(), set.isWarmup(), set.isCompleted()
                        )).toList()
                )).toList();

        return new SessionDetailResponse(
                s.getId(),
                s.getWorkout() != null ? s.getWorkout().getId() : null,
                s.getPlanDay() != null ? s.getPlanDay().getId() : null,
                s.getScheduledWorkout() != null ? s.getScheduledWorkout().getId() : null,
                s.getTitle(),
                s.getStatus(),
                s.getStartedAt(),
                s.getCompletedAt(),
                s.getDurationSeconds(),
                s.getTotalVolumeKg(),
                s.getCaloriesBurned(),
                s.getFeelingRating(),
                s.getNotes(),
                exerciseResponses
        );
    }
}
