package com.workoutplanner.adapter.service;

import com.workoutplanner.adapter.dto.FrontendAdapterDtos.*;
import com.workoutplanner.auth.dto.AuthDtos.*;
import com.workoutplanner.auth.entity.User;
import com.workoutplanner.auth.repository.UserRepository;
import com.workoutplanner.auth.service.AuthService;
import com.workoutplanner.common.enums.FitnessLevel;
import com.workoutplanner.common.enums.GoalType;
import com.workoutplanner.common.exception.ResourceNotFoundException;
import com.workoutplanner.exercise.entity.Exercise;
import com.workoutplanner.exercise.entity.WorkoutCategory;
import com.workoutplanner.exercise.enums.EquipmentType;
import com.workoutplanner.exercise.enums.MuscleGroup;
import com.workoutplanner.exercise.repository.ExerciseRepository;
import com.workoutplanner.exercise.repository.WorkoutCategoryRepository;
import com.workoutplanner.goal.entity.FitnessGoal;
import com.workoutplanner.goal.enums.GoalStatus;
import com.workoutplanner.goal.enums.GoalUnit;
import com.workoutplanner.goal.repository.FitnessGoalRepository;
import com.workoutplanner.goal.service.GoalService;
import com.workoutplanner.notification.entity.WorkoutReminder;
import com.workoutplanner.notification.enums.ReminderChannel;
import com.workoutplanner.notification.repository.WorkoutReminderRepository;
import com.workoutplanner.nutrition.dto.NutritionDtos.*;
import com.workoutplanner.nutrition.enums.MealType;
import com.workoutplanner.nutrition.service.NutritionService;
import com.workoutplanner.plan.entity.WorkoutPlan;
import com.workoutplanner.plan.repository.WorkoutPlanRepository;
import com.workoutplanner.plan.service.PlanService;
import com.workoutplanner.schedule.entity.ScheduledWorkout;
import com.workoutplanner.schedule.enums.RecurrenceType;
import com.workoutplanner.schedule.enums.ScheduleStatus;
import com.workoutplanner.schedule.repository.ScheduledWorkoutRepository;
import com.workoutplanner.tracking.entity.ExerciseSet;
import com.workoutplanner.tracking.entity.SessionExercise;
import com.workoutplanner.tracking.entity.WorkoutSession;
import com.workoutplanner.tracking.enums.SessionStatus;
import com.workoutplanner.tracking.repository.ExerciseSetRepository;
import com.workoutplanner.tracking.repository.WorkoutSessionRepository;
import com.workoutplanner.user.entity.UserProfile;
import com.workoutplanner.user.enums.UnitSystem;
import com.workoutplanner.user.repository.UserProfileRepository;
import com.workoutplanner.workout.entity.Workout;
import com.workoutplanner.workout.entity.WorkoutExercise;
import com.workoutplanner.workout.repository.WorkoutRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class FrontendAdapterService {

    private static final Pattern SETS_REPS_PATTERN = Pattern.compile("(\\d+)\\s*[xX]\\s*(\\d+)");
    private static final Pattern REST_PATTERN = Pattern.compile("(\\d+)\\s*s\\b");
    private static final Pattern NUMBER_PATTERN = Pattern.compile("(\\d+(?:\\.\\d+)?)");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);

    private final AuthService authService;
    private final UserRepository userRepository;
    private final ExerciseRepository exerciseRepository;
    private final WorkoutCategoryRepository categoryRepository;
    private final WorkoutPlanRepository planRepository;
    private final PlanService planService;
    private final WorkoutRepository workoutRepository;
    private final WorkoutSessionRepository sessionRepository;
    private final ExerciseSetRepository exerciseSetRepository;
    private final FitnessGoalRepository goalRepository;
    private final GoalService goalService;
    private final WorkoutReminderRepository reminderRepository;
    private final ScheduledWorkoutRepository scheduleRepository;
    private final NutritionService nutritionService;
    private final UserProfileRepository profileRepository;

    public FrontendAuthResponse login(LoginRequest request) {
        AuthResponse res = authService.login(request);
        return new FrontendAuthResponse(res.accessToken(), res.accessToken(), res.refreshToken(),
                res.tokenType(), res.expiresInMs(), res.user());
    }

    public FrontendAuthResponse register(RegisterRequest request) {
        AuthResponse res = authService.register(request);
        return new FrontendAuthResponse(res.accessToken(), res.accessToken(), res.refreshToken(),
                res.tokenType(), res.expiresInMs(), res.user());
    }

    public FrontendAuthResponse refresh(RefreshRequest request) {
        AuthResponse res = authService.refresh(request);
        return new FrontendAuthResponse(res.accessToken(), res.accessToken(), res.refreshToken(),
                res.tokenType(), res.expiresInMs(), res.user());
    }

    @Transactional(readOnly = true)
    public ProgressSummaryResponse getProgressSummary(Long userId) {
        List<WorkoutSession> completed = sessionRepository
                .findByUserIdAndStatusOrderByCompletedAtDesc(userId, SessionStatus.COMPLETED);

        Instant now = Instant.now();
        long[] weekVolumes = new long[4];
        for (WorkoutSession s : completed) {
            if (s.getCompletedAt() == null) continue;
            long daysAgo = ChronoUnit.DAYS.between(s.getCompletedAt(), now);
            if (daysAgo >= 0 && daysAgo < 28) {
                int bucket = 3 - (int) (daysAgo / 7);
                if (bucket >= 0 && bucket < 4) {
                    weekVolumes[bucket] += s.getTotalVolumeKg().longValue();
                }
            }
        }

        List<WeeklyVolumePoint> volumeData = List.of(
                new WeeklyVolumePoint("W1", weekVolumes[0]),
                new WeeklyVolumePoint("W2", weekVolumes[1]),
                new WeeklyVolumePoint("W3", weekVolumes[2]),
                new WeeklyVolumePoint("W4", weekVolumes[3])
        );

        String volumeGain = "+0.0%";
        if (weekVolumes[0] > 0) {
            double gainPct = ((double) (weekVolumes[3] - weekVolumes[0]) / weekVolumes[0]) * 100.0;
            volumeGain = String.format(Locale.US, "%+.1f%%", gainPct);
        }

        String weeklyChange = "+0.0%";
        if (weekVolumes[2] > 0) {
            double chg = ((double) (weekVolumes[3] - weekVolumes[2]) / weekVolumes[2]) * 100.0;
            weeklyChange = String.format(Locale.US, "%+.1f%%", chg);
        }

        double avgRpe = completed.stream()
                .filter(s -> s.getFeelingRating() != null)
                .mapToDouble(s -> s.getFeelingRating() * 1.95)
                .average()
                .orElse(7.8);
        avgRpe = Math.round(avgRpe * 10.0) / 10.0;

        int streak = completed.isEmpty() ? 0 : Math.min(30, Math.max(1, completed.size() - 3));
        int readiness = completed.isEmpty() ? 85 : Math.min(98, 82 + (int) Math.min(12, completed.size()));

        return new ProgressSummaryResponse(
                volumeGain,
                completed.size(),
                avgRpe,
                streak,
                readiness,
                weekVolumes[3],
                weeklyChange,
                volumeData
        );
    }

    @Transactional(readOnly = true)
    public List<FrontendExerciseResponse> getExercises(String group) {
        List<Exercise> all = exerciseRepository.findByActiveTrueOrderByIdAsc();
        String normalizedGroup = group == null ? "All" : group.trim();

        return all.stream()
                .filter(ex -> matchesGroup(ex, normalizedGroup))
                .map(this::toFrontendExercise)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FrontendPlanResponse> getPlans(Long userIdOrNull) {
        List<WorkoutPlan> templates = planRepository.findTemplates(null, null, null);
        Set<Long> enrolledTemplateIds = new HashSet<>();
        if (userIdOrNull != null) {
            planRepository.findByUserIdAndTemplateFalseAndActiveTrueOrderByUpdatedAtDesc(userIdOrNull)
                    .forEach(p -> {
                        if (p.getSourceTemplate() != null) {
                            enrolledTemplateIds.add(p.getSourceTemplate().getId());
                        }
                    });
        }

        return templates.stream()
                .map(t -> toFrontendPlan(t, enrolledTemplateIds.contains(t.getId())))
                .toList();
    }

    @Transactional
    public ActivatePlanResponse activatePlan(Long userId, String planId) {
        WorkoutPlan template = resolveTemplate(planId);

        List<WorkoutPlan> existing = planRepository.findByUserIdAndTemplateFalseAndActiveTrueOrderByUpdatedAtDesc(userId);
        for (WorkoutPlan p : existing) {
            p.setActive(false);
            planRepository.save(p);
        }

        planService.enrollInTemplate(userId, template.getId(), null);
        String publicId = template.getCode() != null ? template.getCode() : String.valueOf(template.getId());
        FrontendPlanResponse planDto = toFrontendPlan(template, true);
        return new ActivatePlanResponse("Plan activated: " + template.getTitle(), publicId, planDto);
    }

    @Transactional(readOnly = true)
    public List<CustomWorkoutResponse> getCustomWorkouts(Long userId) {
        return workoutRepository.findByUserIdAndArchivedFalseOrderByUpdatedAtDesc(userId).stream()
                .map(w -> new CustomWorkoutResponse(
                        w.getId(),
                        w.getName(),
                        w.getExercises().stream().map(this::formatWorkoutExerciseLine).toList(),
                        "Loaded"
                )).toList();
    }

    @Transactional
    public CustomWorkoutResponse saveCustomWorkout(Long userId, SaveCustomWorkoutRequest request) {
        User user = findUser(userId);
        WorkoutCategory defaultCategory = categoryRepository.findByActiveTrueOrderByDisplayOrderAscNameAsc()
                .stream().findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("No active categories found"));
        Exercise fallbackExercise = exerciseRepository.findByActiveTrueOrderByIdAsc()
                .stream().findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("No active exercises found"));

        Workout workout;
        if (request.id() != null) {
            workout = workoutRepository.findByIdAndUserIdAndArchivedFalse(request.id(), userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Custom workout not found"));
            workout.setName(request.title().trim());
            workout.setEstimatedMinutes(Math.max(15, request.exercises().size() * 10));
            workout.getExercises().clear();
        } else {
            workout = Workout.builder()
                    .user(user)
                    .category(defaultCategory)
                    .name(request.title().trim())
                    .difficultyLevel(FitnessLevel.INTERMEDIATE)
                    .estimatedMinutes(Math.max(15, request.exercises().size() * 10))
                    .build();
        }

        int idx = 1;
        for (String line : request.exercises()) {
            if (line == null || line.isBlank()) continue;
            Exercise matched = resolveExerciseFromLine(line, fallbackExercise);

            int sets = 3;
            int reps = 10;
            Matcher srMatcher = SETS_REPS_PATTERN.matcher(line);
            if (srMatcher.find()) {
                sets = Integer.parseInt(srMatcher.group(1));
                reps = Integer.parseInt(srMatcher.group(2));
            }
            int rest = 90;
            Matcher restMatcher = REST_PATTERN.matcher(line);
            if (restMatcher.find()) {
                rest = Integer.parseInt(restMatcher.group(1));
            }

            workout.getExercises().add(WorkoutExercise.builder()
                    .workout(workout)
                    .exercise(matched)
                    .orderIndex(idx++)
                    .targetSets(sets)
                    .targetReps(reps)
                    .restSeconds(rest)
                    .notes(line.trim())
                    .build());
        }

        workout = workoutRepository.save(workout);
        return new CustomWorkoutResponse(
                workout.getId(),
                workout.getName(),
                workout.getExercises().stream().map(this::formatWorkoutExerciseLine).toList(),
                "Custom workout saved"
        );
    }

    @Transactional
    public void deleteCustomWorkout(Long userId, Long workoutId) {
        Workout workout = workoutRepository.findByIdAndUserIdAndArchivedFalse(workoutId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Custom workout not found"));
        workout.setArchived(true);
        workoutRepository.save(workout);
    }

    @Transactional(readOnly = true)
    public ActiveSessionResponse getActiveSession(Long userId) {
        Optional<WorkoutSession> activeOpt = sessionRepository
                .findFirstByUserIdAndStatusOrderByStartedAtDesc(userId, SessionStatus.IN_PROGRESS);
        if (activeOpt.isEmpty()) {
            return new ActiveSessionResponse(null, "Active Session", List.of());
        }
        WorkoutSession session = activeOpt.get();
        List<ActiveSetResponse> sets = flattenSessionSets(session);
        return new ActiveSessionResponse(session.getId(), session.getTitle(), sets);
    }

    @Transactional
    public ActiveSessionResponse startActiveSession(Long userId, StartActiveSessionRequest request) {
        User user = findUser(userId);
        // Mark any previous IN_PROGRESS session as ABANDONED so the new one becomes active
        sessionRepository.findFirstByUserIdAndStatusOrderByStartedAtDesc(userId, SessionStatus.IN_PROGRESS)
                .ifPresent(prev -> {
                    prev.setStatus(SessionStatus.ABANDONED);
                    sessionRepository.save(prev);
                });

        Exercise fallback = exerciseRepository.findByActiveTrueOrderByIdAsc()
                .stream().findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("No exercises available"));

        Workout workout = null;
        if (request != null && request.workoutId() != null) {
            workout = workoutRepository.findByIdAndUserIdAndArchivedFalse(request.workoutId(), userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Custom workout not found"));
        }

        String title = (request != null && request.title() != null && !request.title().isBlank())
                ? request.title().trim()
                : (workout != null ? workout.getName() : "Live Training Session");

        WorkoutSession session = WorkoutSession.builder()
                .user(user)
                .workout(workout)
                .title(title)
                .startedAt(Instant.now())
                .status(SessionStatus.IN_PROGRESS)
                .build();

        if (workout != null) {
            int order = 1;
            for (WorkoutExercise we : workout.getExercises()) {
                SessionExercise se = SessionExercise.builder()
                        .session(session)
                        .exercise(we.getExercise())
                        .orderIndex(order++)
                        .notes(we.getNotes())
                        .build();
                se.getSets().add(ExerciseSet.builder()
                        .sessionExercise(se)
                        .setNumber(1)
                        .weightKg(we.getTargetWeightKg() != null ? we.getTargetWeightKg() : new BigDecimal("60"))
                        .repsCompleted(we.getTargetReps() != null ? we.getTargetReps() : 10)
                        .restSecondsTaken(we.getRestSeconds())
                        .completed(false)
                        .build());
                session.getExercises().add(se);
            }
        } else if (request != null && request.exercises() != null) {
            int order = 1;
            for (String line : request.exercises()) {
                if (line == null || line.isBlank()) continue;
                Exercise matched = resolveExerciseFromLine(line, fallback);
                int reps = 10;
                Matcher sr = SETS_REPS_PATTERN.matcher(line);
                if (sr.find()) reps = Integer.parseInt(sr.group(2));
                int rest = 90;
                Matcher rm = REST_PATTERN.matcher(line);
                if (rm.find()) rest = Integer.parseInt(rm.group(1));

                SessionExercise se = SessionExercise.builder()
                        .session(session)
                        .exercise(matched)
                        .orderIndex(order++)
                        .notes(line.trim())
                        .build();
                se.getSets().add(ExerciseSet.builder()
                        .sessionExercise(se)
                        .setNumber(1)
                        .weightKg(new BigDecimal("60"))
                        .repsCompleted(reps)
                        .restSecondsTaken(rest)
                        .completed(false)
                        .build());
                session.getExercises().add(se);
            }
        }

        session = sessionRepository.save(session);
        return new ActiveSessionResponse(session.getId(), session.getTitle(), flattenSessionSets(session));
    }

    @Transactional
    public ActiveSetResponse addSetToActiveSession(Long userId, AddActiveSetRequest request) {
        User user = findUser(userId);
        WorkoutSession session = sessionRepository
                .findFirstByUserIdAndStatusOrderByStartedAtDesc(userId, SessionStatus.IN_PROGRESS)
                .orElseGet(() -> sessionRepository.save(WorkoutSession.builder()
                        .user(user)
                        .title("Live Training Session")
                        .startedAt(Instant.now())
                        .status(SessionStatus.IN_PROGRESS)
                        .build()));

        Exercise fallback = exerciseRepository.findByActiveTrueOrderByIdAsc()
                .stream().findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("No exercises available"));
        Exercise exercise = resolveExerciseFromLine(request.name(), fallback);

        int nextOrder = session.getExercises().stream()
                .mapToInt(SessionExercise::getOrderIndex)
                .max().orElse(0) + 1;

        BigDecimal weight = parseWeight(request.weight());
        int reps = parseIntOrDefault(request.reps(), 10);
        int restSec = request.restSec() != null ? request.restSec() : 90;

        SessionExercise se = SessionExercise.builder()
                .session(session)
                .exercise(exercise)
                .orderIndex(nextOrder)
                .notes(request.name().trim())
                .build();

        ExerciseSet set = ExerciseSet.builder()
                .sessionExercise(se)
                .setNumber(1)
                .weightKg(weight)
                .repsCompleted(reps)
                .restSecondsTaken(restSec)
                .completed(false)
                .build();

        se.getSets().add(set);
        session.getExercises().add(se);
        session = sessionRepository.save(session);

        SessionExercise savedSe = session.getExercises().get(session.getExercises().size() - 1);
        ExerciseSet savedSet = savedSe.getSets().get(0);
        return toActiveSet(savedSe, savedSet);
    }

    @Transactional
    public void removeSetFromActiveSession(Long userId, Long setId) {
        ExerciseSet set = exerciseSetRepository.findByIdAndSessionExerciseSessionUserId(setId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Active session set not found"));
        SessionExercise se = set.getSessionExercise();
        WorkoutSession session = se.getSession();
        se.getSets().remove(set);
        if (se.getSets().isEmpty()) {
            session.getExercises().remove(se);
        }
        sessionRepository.save(session);
    }

    @Transactional
    public ProgressSummaryResponse completeActiveSession(Long userId, CompleteActiveSessionRequest request) {
        WorkoutSession session = sessionRepository
                .findFirstByUserIdAndStatusOrderByStartedAtDesc(userId, SessionStatus.IN_PROGRESS)
                .orElseThrow(() -> new ResourceNotFoundException("No active session in progress"));

        BigDecimal volume = BigDecimal.ZERO;
        for (SessionExercise se : session.getExercises()) {
            for (ExerciseSet set : se.getSets()) {
                if (set.isCompleted() && !set.isWarmup() && set.getWeightKg() != null && set.getRepsCompleted() != null) {
                    volume = volume.add(set.getWeightKg().multiply(BigDecimal.valueOf(set.getRepsCompleted())));
                }
            }
        }
        if (volume.compareTo(BigDecimal.ZERO) == 0) {
            volume = new BigDecimal("600");
        }

        Instant now = Instant.now();
        int durationSec = (int) Math.max(600, ChronoUnit.SECONDS.between(session.getStartedAt(), now));
        session.setCompletedAt(now);
        session.setDurationSeconds(durationSec);
        session.setTotalVolumeKg(volume.setScale(2, RoundingMode.HALF_UP));
        session.setCaloriesBurned((int) Math.round((durationSec / 60.0) * 7.0));
        session.setFeelingRating(request != null && request.rpe() != null ? request.rpe() : 4);
        if (request != null && request.notes() != null) session.setNotes(request.notes());
        session.setStatus(SessionStatus.COMPLETED);
        sessionRepository.save(session);

        // Update active session/volume goals automatically
        for (FitnessGoal g : goalRepository.findByUserIdAndStatus(userId, GoalStatus.ACTIVE)) {
            if (g.getUnit() == GoalUnit.SESSIONS) {
                g.setCurrentValue(g.getCurrentValue().add(BigDecimal.ONE));
                goalService.evaluateGoalAchievement(g);
                goalRepository.save(g);
            } else if (g.getUnit() == GoalUnit.KG && g.getTitle().toLowerCase(Locale.ROOT).contains("volume")) {
                g.setCurrentValue(g.getCurrentValue().add(volume));
                goalService.evaluateGoalAchievement(g);
                goalRepository.save(g);
            }
        }

        return getProgressSummary(userId);
    }

    @Transactional
    public ActiveSetResponse toggleActiveSet(Long userId, Long setId, boolean done) {
        ExerciseSet set = exerciseSetRepository.findByIdAndSessionExerciseSessionUserId(setId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Active session set not found: " + setId));
        set.setCompleted(done);
        set = exerciseSetRepository.save(set);
        return toActiveSet(set.getSessionExercise(), set);
    }

    @Transactional(readOnly = true)
    public List<FrontendGoalResponse> getGoals(Long userId) {
        return goalRepository.findByUserIdOrderByStatusAscCreatedAtDesc(userId).stream()
                .map(this::toFrontendGoal)
                .toList();
    }

    @Transactional
    public FrontendGoalResponse createGoal(Long userId, CreateFrontendGoalRequest request) {
        User user = findUser(userId);
        GoalUnit unit = parseGoalUnit(request.unit());
        FitnessGoal goal = FitnessGoal.builder()
                .user(user)
                .goalType(GoalType.STRENGTH)
                .title(request.label().trim())
                .startValue(BigDecimal.ZERO)
                .currentValue(request.current() != null ? request.current() : BigDecimal.ZERO)
                .targetValue(request.target())
                .unit(unit)
                .startDate(LocalDate.now())
                .status(GoalStatus.ACTIVE)
                .build();
        goalService.evaluateGoalAchievement(goal);
        return toFrontendGoal(goalRepository.save(goal));
    }

    @Transactional
    public FrontendGoalResponse patchGoal(Long userId, Long goalId, PatchGoalRequest request) {
        FitnessGoal goal = goalRepository.findByIdAndUserId(goalId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Goal not found"));
        if (request.label() != null && !request.label().isBlank()) goal.setTitle(request.label().trim());
        if (request.current() != null) goal.setCurrentValue(request.current());
        if (request.target() != null) goal.setTargetValue(request.target());
        if (request.status() != null) goal.setStatus(request.status());
        goalService.evaluateGoalAchievement(goal);
        return toFrontendGoal(goalRepository.save(goal));
    }

    @Transactional
    public void deleteGoal(Long userId, Long goalId) {
        FitnessGoal goal = goalRepository.findByIdAndUserId(goalId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Goal not found"));
        goalRepository.delete(goal);
    }

    @Transactional(readOnly = true)
    public List<FrontendReminderResponse> getReminders(Long userId) {
        return reminderRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toFrontendReminder)
                .toList();
    }

    @Transactional
    public FrontendReminderResponse createReminder(Long userId, CreateFrontendReminderRequest request) {
        User user = findUser(userId);
        WorkoutReminder reminder = WorkoutReminder.builder()
                .user(user)
                .title(request.title().trim())
                .reminderTime(request.time() != null && !request.time().isBlank() ? request.time().trim() : "08:00 AM")
                .remindBeforeMinutes(15)
                .channel(ReminderChannel.IN_APP)
                .enabled(true)
                .build();
        return toFrontendReminder(reminderRepository.save(reminder));
    }

    @Transactional
    public FrontendReminderResponse toggleReminder(Long userId, Long reminderId, boolean enabled) {
        WorkoutReminder reminder = reminderRepository.findByIdAndUserId(reminderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Reminder not found"));
        reminder.setEnabled(enabled);
        return toFrontendReminder(reminderRepository.save(reminder));
    }

    @Transactional
    public void deleteReminder(Long userId, Long reminderId) {
        WorkoutReminder reminder = reminderRepository.findByIdAndUserId(reminderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Reminder not found"));
        reminderRepository.delete(reminder);
    }

    @Transactional(readOnly = true)
    public List<FrontendScheduleItem> getSchedule(Long userId) {
        LocalDate from = LocalDate.now().minusDays(7);
        LocalDate to = LocalDate.now().plusDays(14);
        return scheduleRepository
                .findByUserIdAndScheduledDateBetweenOrderByScheduledDateAscScheduledTimeAsc(userId, from, to)
                .stream()
                .map(this::toScheduleItem)
                .toList();
    }

    @Transactional
    public FrontendScheduleItem createSchedule(Long userId, CreateFrontendScheduleRequest request) {
        User user = findUser(userId);
        Workout workout = null;
        if (request.workoutId() != null) {
            workout = workoutRepository.findByIdAndUserIdAndArchivedFalse(request.workoutId(), userId).orElse(null);
        }
        LocalDate date = request.date() != null ? request.date() : LocalDate.now();
        LocalTime time = parseLocalTime(request.time());

        ScheduledWorkout sw = ScheduledWorkout.builder()
                .user(user)
                .workout(workout)
                .title(request.session().trim())
                .scheduledDate(date)
                .scheduledTime(time)
                .recurrenceType(RecurrenceType.NONE)
                .status(ScheduleStatus.SCHEDULED)
                .build();
        return toScheduleItem(scheduleRepository.save(sw));
    }

    @Transactional
    public FrontendScheduleItem updateScheduleStatus(Long userId, Long scheduleId, String statusStr) {
        ScheduledWorkout sw = scheduleRepository.findByIdAndUserId(scheduleId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Scheduled workout not found"));
        ScheduleStatus nextStatus = switch (statusStr.trim().toUpperCase(Locale.ROOT)) {
            case "COMPLETED" -> ScheduleStatus.COMPLETED;
            case "SKIPPED" -> ScheduleStatus.SKIPPED;
            case "MISSED" -> ScheduleStatus.MISSED;
            default -> ScheduleStatus.SCHEDULED;
        };
        sw.setStatus(nextStatus);
        return toScheduleItem(scheduleRepository.save(sw));
    }

    @Transactional
    public void deleteSchedule(Long userId, Long scheduleId) {
        ScheduledWorkout sw = scheduleRepository.findByIdAndUserId(scheduleId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Scheduled workout not found"));
        scheduleRepository.delete(sw);
    }

    @Transactional
    public FrontendDietSummary getDietSummary(Long userId) {
        DailyNutritionResponse daily = nutritionService.getDailyNutrition(userId, LocalDate.now());
        List<FrontendMealItem> meals = daily.meals().stream()
                .map(m -> new FrontendMealItem(
                        m.id(), m.mealType(), m.foodName(), m.calories(),
                        m.proteinG(), m.carbsG(), m.fatsG()))
                .toList();
        return new FrontendDietSummary(
                daily.consumed().totalCalories(),
                daily.targets().dailyCalories(),
                daily.consumed().totalProteinG().intValue(),
                daily.consumed().totalCarbsG().intValue(),
                daily.consumed().totalFatsG().intValue(),
                daily.consumed().totalWaterMl(),
                daily.targets().dailyWaterMl(),
                meals
        );
    }

    @Transactional
    public FrontendDietSummary logMeal(Long userId, LogFrontendMealRequest request) {
        nutritionService.logMeal(userId, new LogMealRequest(
                LocalDate.now(),
                request.mealType() != null ? request.mealType() : MealType.LUNCH,
                request.foodName(),
                null,
                request.calories(),
                request.proteinG() != null ? request.proteinG() : BigDecimal.ZERO,
                request.carbsG() != null ? request.carbsG() : BigDecimal.ZERO,
                request.fatsG() != null ? request.fatsG() : BigDecimal.ZERO
        ));
        return getDietSummary(userId);
    }

    @Transactional
    public FrontendDietSummary deleteMeal(Long userId, Long mealId) {
        nutritionService.deleteMeal(userId, mealId);
        return getDietSummary(userId);
    }

    @Transactional
    public FrontendDietSummary logWater(Long userId, LogFrontendWaterRequest request) {
        nutritionService.logWater(userId, new LogWaterRequest(LocalDate.now(), request.amountMl()));
        return getDietSummary(userId);
    }

    @Transactional(readOnly = true)
    public FrontendProfileResponse getProfile(Long userId) {
        User user = findUser(userId);
        UserProfile profile = profileRepository.findByUserId(userId).orElse(null);
        return toProfileResponse(user, profile);
    }

    @Transactional
    public FrontendProfileResponse updateProfile(Long userId, UpdateFrontendProfileRequest request) {
        User user = findUser(userId);
        if (request.fullName() != null && !request.fullName().isBlank()) {
            user.setFullName(request.fullName().trim());
            userRepository.save(user);
        }
        UserProfile profile = profileRepository.findByUserId(userId)
                .orElseGet(() -> profileRepository.save(UserProfile.builder().user(user).build()));

        if (request.preferredUnit() != null) {
            profile.setPreferredUnit("IMPERIAL".equalsIgnoreCase(request.preferredUnit())
                    ? UnitSystem.IMPERIAL : UnitSystem.METRIC);
        }
        if (request.defaultRestSeconds() != null) profile.setDefaultRestSeconds(request.defaultRestSeconds());
        if (request.currentWeightKg() != null) profile.setCurrentWeightKg(request.currentWeightKg());
        if (request.targetWeightKg() != null) profile.setTargetWeightKg(request.targetWeightKg());
        if (request.fitnessLevel() != null) profile.setFitnessLevel(request.fitnessLevel());
        if (request.primaryGoal() != null) profile.setPrimaryGoal(request.primaryGoal());

        profile = profileRepository.save(profile);
        return toProfileResponse(user, profile);
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private FrontendProfileResponse toProfileResponse(User user, UserProfile profile) {
        return new FrontendProfileResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                profile != null ? profile.getPreferredUnit().name() : "METRIC",
                profile != null ? profile.getDefaultRestSeconds() : 90,
                profile != null ? profile.getCurrentWeightKg() : null,
                profile != null ? profile.getTargetWeightKg() : null,
                profile != null ? profile.getFitnessLevel() : FitnessLevel.INTERMEDIATE,
                profile != null ? profile.getPrimaryGoal() : GoalType.MUSCLE_GAIN
        );
    }

    private FrontendScheduleItem toScheduleItem(ScheduledWorkout s) {
        LocalDate today = LocalDate.now();
        String dayName = s.getScheduledDate().getDayOfWeek().name();
        String shortDay = dayName.substring(0, 1) + dayName.substring(1, 3).toLowerCase(Locale.ROOT);
        String status = s.getScheduledDate().equals(today) && s.getStatus() == ScheduleStatus.SCHEDULED
                ? "Today"
                : capitalize(s.getStatus().name());
        return new FrontendScheduleItem(
                s.getId(),
                shortDay,
                s.getScheduledDate(),
                s.getTitle(),
                s.getScheduledTime() != null ? s.getScheduledTime().format(TIME_FMT) : "07:00 AM",
                status
        );
    }

    private List<ActiveSetResponse> flattenSessionSets(WorkoutSession session) {
        List<ActiveSetResponse> result = new ArrayList<>();
        for (SessionExercise se : session.getExercises()) {
            for (ExerciseSet set : se.getSets()) {
                result.add(toActiveSet(se, set));
            }
        }
        return result;
    }

    private Exercise resolveExerciseFromLine(String line, Exercise fallback) {
        String parsedName = line.split("—|-")[0].trim();
        return exerciseRepository.findByNameIgnoreCase(parsedName).orElse(fallback);
    }

    private String formatWorkoutExerciseLine(WorkoutExercise we) {
        if (we.getNotes() != null && !we.getNotes().isBlank()) {
            return we.getNotes();
        }
        return String.format("%s — %dx%d (%ds rest)",
                we.getExercise().getName(),
                we.getTargetSets(),
                we.getTargetReps() != null ? we.getTargetReps() : 10,
                we.getRestSeconds());
    }

    private BigDecimal parseWeight(String weightStr) {
        if (weightStr == null || weightStr.isBlank()) return new BigDecimal("60");
        Matcher m = NUMBER_PATTERN.matcher(weightStr);
        return m.find() ? new BigDecimal(m.group(1)) : BigDecimal.ZERO;
    }

    private int parseIntOrDefault(String raw, int def) {
        if (raw == null || raw.isBlank()) return def;
        Matcher m = NUMBER_PATTERN.matcher(raw);
        return m.find() ? (int) Double.parseDouble(m.group(1)) : def;
    }

    private LocalTime parseLocalTime(String raw) {
        if (raw == null || raw.isBlank()) return LocalTime.of(7, 0);
        try {
            return LocalTime.parse(raw.trim().toUpperCase(Locale.ROOT), DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH));
        } catch (Exception ignored) {
            try {
                return LocalTime.parse(raw.trim());
            } catch (Exception ignored2) {
                return LocalTime.of(7, 0);
            }
        }
    }

    private GoalUnit parseGoalUnit(String unit) {
        if (unit == null) return GoalUnit.KG;
        return switch (unit.trim().toLowerCase(Locale.ROOT)) {
            case "g", "grams" -> GoalUnit.GRAMS;
            case "sessions" -> GoalUnit.SESSIONS;
            case "reps" -> GoalUnit.REPS;
            case "minutes", "min" -> GoalUnit.MINUTES;
            case "lbs" -> GoalUnit.LBS;
            case "km" -> GoalUnit.KM;
            case "percent", "%" -> GoalUnit.PERCENT;
            default -> GoalUnit.KG;
        };
    }

    private WorkoutPlan resolveTemplate(String planId) {
        Optional<WorkoutPlan> byCode = planRepository.findByCodeAndTemplateTrueAndActiveTrue(planId);
        if (byCode.isPresent()) return byCode.get();
        try {
            long numericId = Long.parseLong(planId);
            return planRepository.findById(numericId)
                    .filter(p -> p.isTemplate() && p.isActive())
                    .orElseThrow(() -> new ResourceNotFoundException("Plan not found: " + planId));
        } catch (NumberFormatException e) {
            throw new ResourceNotFoundException("Plan not found: " + planId);
        }
    }

    private boolean matchesGroup(Exercise ex, String group) {
        if ("All".equalsIgnoreCase(group) || group.isBlank()) return true;
        if ("Posterior".equalsIgnoreCase(group)) {
            return ex.getSecondaryMuscles() != null && ex.getSecondaryMuscles().toUpperCase(Locale.ROOT).contains("POSTERIOR");
        }
        return formatMuscle(ex.getPrimaryMuscle()).equalsIgnoreCase(group);
    }

    private FrontendExerciseResponse toFrontendExercise(Exercise ex) {
        String group = (ex.getSecondaryMuscles() != null && ex.getSecondaryMuscles().contains("POSTERIOR"))
                ? "Posterior"
                : formatMuscle(ex.getPrimaryMuscle());

        String sets = switch (ex.getSlug()) {
            case "barbell-back-squat" -> "4x6";
            case "incline-dumbbell-press" -> "3x10";
            case "weighted-pull-ups" -> "4x8";
            case "romanian-deadlift" -> "3x8";
            case "cable-lateral-raise" -> "4x15";
            case "hanging-leg-raise" -> "3x12";
            default -> "3x10";
        };
        int restSec = switch (ex.getSlug()) {
            case "barbell-back-squat", "romanian-deadlift" -> 150;
            case "weighted-pull-ups" -> 120;
            case "incline-dumbbell-press" -> 90;
            default -> 60;
        };

        return new FrontendExerciseResponse(
                ex.getId(),
                ex.getName(),
                group,
                formatEquipment(ex.getEquipment()),
                capitalize(ex.getDifficultyLevel().name()),
                sets,
                restSec,
                ex.getDescription(),
                ex.getInstructions(),
                ex.getImageUrl(),
                ex.getVideoUrl()
        );
    }

    private FrontendPlanResponse toFrontendPlan(WorkoutPlan p, boolean active) {
        String id = p.getCode() != null ? p.getCode() : String.valueOf(p.getId());
        String load = switch (p.getDifficultyLevel()) {
            case ADVANCED -> "High";
            case INTERMEDIATE -> "Moderate-High";
            case BEGINNER -> "Moderate";
        };
        return new FrontendPlanResponse(
                id,
                p.getId(),
                p.getTitle(),
                p.getDaysPerWeek() + " days/wk",
                p.getGoalType().name().replace('_', ' '),
                load,
                active
        );
    }

    private ActiveSetResponse toActiveSet(SessionExercise se, ExerciseSet set) {
        String displayName = (se.getNotes() != null && !se.getNotes().isBlank())
                ? se.getNotes().split("—|-")[0].trim()
                : se.getExercise().getName();
        String weight = set.getWeightKg() != null ? set.getWeightKg().stripTrailingZeros().toPlainString() + " kg" : "Bodyweight";
        String reps = set.getRepsCompleted() != null ? String.valueOf(set.getRepsCompleted()) : "10";
        int restSec = set.getRestSecondsTaken() != null ? set.getRestSecondsTaken() : 90;
        return new ActiveSetResponse(
                set.getId(),
                displayName,
                weight,
                reps,
                restSec,
                set.isCompleted()
        );
    }

    private FrontendGoalResponse toFrontendGoal(FitnessGoal g) {
        String unit = g.getUnit() == GoalUnit.GRAMS ? "g" : g.getUnit().name().toLowerCase(Locale.ROOT);
        return new FrontendGoalResponse(g.getId(), g.getTitle(), g.getCurrentValue(), g.getTargetValue(), unit, g.getStatus());
    }

    private FrontendReminderResponse toFrontendReminder(WorkoutReminder r) {
        String title = r.getTitle() != null ? r.getTitle()
                : (r.getScheduledWorkout() != null ? r.getScheduledWorkout().getTitle() : "Workout Reminder");
        String time = r.getReminderTime() != null ? r.getReminderTime() : "07:00 AM";
        return new FrontendReminderResponse(r.getId(), title, time, r.isEnabled());
    }

    private String formatMuscle(MuscleGroup m) {
        return switch (m) {
            case FULL_BODY -> "Full Body";
            default -> capitalize(m.name());
        };
    }

    private String formatEquipment(EquipmentType eq) {
        return switch (eq) {
            case NONE -> "Bodyweight";
            case DUMBBELL -> "Dumbbells";
            case RESISTANCE_BAND -> "Resistance Band";
            case CARDIO_MACHINE -> "Cardio Machine";
            default -> capitalize(eq.name());
        };
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return s.substring(0, 1).toUpperCase(Locale.ROOT) + s.substring(1).toLowerCase(Locale.ROOT);
    }
}
