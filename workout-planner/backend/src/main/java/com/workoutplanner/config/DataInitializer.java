package com.workoutplanner.config;

import com.workoutplanner.auth.entity.User;
import com.workoutplanner.auth.repository.UserRepository;
import com.workoutplanner.common.enums.FitnessLevel;
import com.workoutplanner.common.enums.GoalType;
import com.workoutplanner.common.enums.UserRole;
import com.workoutplanner.common.enums.UserStatus;
import com.workoutplanner.exercise.entity.Exercise;
import com.workoutplanner.exercise.repository.ExerciseRepository;
import com.workoutplanner.goal.entity.FitnessGoal;
import com.workoutplanner.goal.enums.GoalStatus;
import com.workoutplanner.goal.enums.GoalUnit;
import com.workoutplanner.goal.repository.FitnessGoalRepository;
import com.workoutplanner.notification.entity.WorkoutReminder;
import com.workoutplanner.notification.enums.ReminderChannel;
import com.workoutplanner.notification.repository.WorkoutReminderRepository;
import com.workoutplanner.nutrition.entity.MealLog;
import com.workoutplanner.nutrition.entity.NutritionTarget;
import com.workoutplanner.nutrition.enums.MealType;
import com.workoutplanner.nutrition.repository.MealLogRepository;
import com.workoutplanner.nutrition.repository.NutritionTargetRepository;
import com.workoutplanner.schedule.entity.ScheduledWorkout;
import com.workoutplanner.schedule.enums.ScheduleStatus;
import com.workoutplanner.schedule.repository.ScheduledWorkoutRepository;
import com.workoutplanner.tracking.entity.ExerciseSet;
import com.workoutplanner.tracking.entity.SessionExercise;
import com.workoutplanner.tracking.entity.WorkoutSession;
import com.workoutplanner.tracking.enums.SessionStatus;
import com.workoutplanner.tracking.repository.WorkoutSessionRepository;
import com.workoutplanner.user.entity.UserProfile;
import com.workoutplanner.user.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final PasswordEncoder passwordEncoder;
    private final FitnessGoalRepository goalRepository;
    private final WorkoutReminderRepository reminderRepository;
    private final WorkoutSessionRepository sessionRepository;
    private final ExerciseRepository exerciseRepository;
    private final ScheduledWorkoutRepository scheduleRepository;
    private final NutritionTargetRepository nutritionTargetRepository;
    private final MealLogRepository mealLogRepository;

    @Override
    @Transactional
    public void run(String... args) {
        seedUserIfMissing("admin@workoutplanner.local", "Admin@123", "Platform Admin", UserRole.ADMIN,
                30, new BigDecimal("178.0"), new BigDecimal("75.0"), new BigDecimal("75.0"),
                FitnessLevel.ADVANCED, GoalType.STRENGTH);

        User demo = seedUserIfMissing("demo@workoutplanner.local", "Demo@123", "Demo Athlete", UserRole.USER,
                26, new BigDecimal("175.0"), new BigDecimal("78.5"), new BigDecimal("72.0"),
                FitnessLevel.BEGINNER, GoalType.WEIGHT_LOSS);

        User alex = seedUserIfMissing("alex@example.com", "Demo@123", "Alex Mercer", UserRole.USER,
                28, new BigDecimal("180.0"), new BigDecimal("81.0"), new BigDecimal("78.0"),
                FitnessLevel.INTERMEDIATE, GoalType.MUSCLE_GAIN);

        seedMemberWorkspaceData(alex);
        seedMemberWorkspaceData(demo);
    }

    private User seedUserIfMissing(String email, String rawPassword, String fullName, UserRole role,
                                   int age, BigDecimal heightCm, BigDecimal currentWeight, BigDecimal targetWeight,
                                   FitnessLevel level, GoalType goal) {
        return userRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            User user = userRepository.save(User.builder()
                    .email(email)
                    .passwordHash(passwordEncoder.encode(rawPassword))
                    .fullName(fullName)
                    .role(role)
                    .status(UserStatus.ACTIVE)
                    .emailVerified(true)
                    .build());

            profileRepository.save(UserProfile.builder()
                    .user(user)
                    .age(age)
                    .heightCm(heightCm)
                    .currentWeightKg(currentWeight)
                    .targetWeightKg(targetWeight)
                    .fitnessLevel(level)
                    .primaryGoal(goal)
                    .defaultRestSeconds(90)
                    .build());

            log.info("Seeded default {} account: {}", role, email);
            return user;
        });
    }

    private void seedMemberWorkspaceData(User user) {
        if (goalRepository.findByUserIdOrderByStatusAscCreatedAtDesc(user.getId()).isEmpty()) {
            goalRepository.saveAll(List.of(
                    FitnessGoal.builder()
                            .user(user).goalType(GoalType.STRENGTH).title("Weekly training volume")
                            .startValue(BigDecimal.ZERO).currentValue(new BigDecimal("6420"))
                            .targetValue(new BigDecimal("7000")).unit(GoalUnit.KG)
                            .startDate(LocalDate.now().minusDays(7)).status(GoalStatus.ACTIVE).build(),
                    FitnessGoal.builder()
                            .user(user).goalType(GoalType.ENDURANCE).title("Monthly sessions")
                            .startValue(BigDecimal.ZERO).currentValue(new BigDecimal("15"))
                            .targetValue(new BigDecimal("20")).unit(GoalUnit.SESSIONS)
                            .startDate(LocalDate.now().minusDays(21)).status(GoalStatus.ACTIVE).build(),
                    FitnessGoal.builder()
                            .user(user).goalType(GoalType.MUSCLE_GAIN).title("Daily protein intake")
                            .startValue(BigDecimal.ZERO).currentValue(new BigDecimal("162"))
                            .targetValue(new BigDecimal("185")).unit(GoalUnit.GRAMS)
                            .startDate(LocalDate.now()).status(GoalStatus.ACTIVE).build()
            ));
        }

        if (reminderRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).isEmpty()) {
            reminderRepository.saveAll(List.of(
                    WorkoutReminder.builder()
                            .user(user).title("Pre-workout electrolytes").reminderTime("06:30 AM")
                            .remindBeforeMinutes(30).channel(ReminderChannel.IN_APP).enabled(true).build(),
                    WorkoutReminder.builder()
                            .user(user).title("Evening mobility stretch").reminderTime("08:30 PM")
                            .remindBeforeMinutes(15).channel(ReminderChannel.IN_APP).enabled(true).build(),
                    WorkoutReminder.builder()
                            .user(user).title("Log bodyweight & sleep RPE").reminderTime("10:15 PM")
                            .remindBeforeMinutes(15).channel(ReminderChannel.IN_APP).enabled(false).build()
            ));
        }

        if (nutritionTargetRepository.findByUserId(user.getId()).isEmpty()) {
            nutritionTargetRepository.save(NutritionTarget.builder()
                    .user(user).dailyCalories(2640).dailyProteinG(185)
                    .dailyCarbsG(295).dailyFatsG(72).dailyWaterMl(3000).build());
        }

        if (mealLogRepository.findByUserIdAndLogDateOrderByLoggedAtAsc(user.getId(), LocalDate.now()).isEmpty()) {
            mealLogRepository.save(MealLog.builder()
                    .user(user).logDate(LocalDate.now()).mealType(MealType.LUNCH)
                    .foodName("Steak & Rice Power Bowl").calories(2640)
                    .proteinG(new BigDecimal("162")).carbsG(new BigDecimal("295")).fatsG(new BigDecimal("72"))
                    .build());
        }

        if (scheduleRepository.findByUserIdAndScheduledDateBetweenOrderByScheduledDateAscScheduledTimeAsc(
                user.getId(), LocalDate.now().minusDays(7), LocalDate.now().plusDays(7)).isEmpty()) {
            LocalDate today = LocalDate.now();
            scheduleRepository.saveAll(List.of(
                    ScheduledWorkout.builder().user(user).title("Upper Power").scheduledDate(today.minusDays(3))
                            .scheduledTime(LocalTime.of(7, 0)).status(ScheduleStatus.COMPLETED).build(),
                    ScheduledWorkout.builder().user(user).title("Lower Strength").scheduledDate(today.minusDays(2))
                            .scheduledTime(LocalTime.of(7, 0)).status(ScheduleStatus.COMPLETED).build(),
                    ScheduledWorkout.builder().user(user).title("Active Recovery & Mobility").scheduledDate(today.minusDays(1))
                            .scheduledTime(LocalTime.of(18, 0)).status(ScheduleStatus.COMPLETED).build(),
                    ScheduledWorkout.builder().user(user).title("Push Hypertrophy").scheduledDate(today)
                            .scheduledTime(LocalTime.of(7, 0)).status(ScheduleStatus.SCHEDULED).build(),
                    ScheduledWorkout.builder().user(user).title("Pull Hypertrophy").scheduledDate(today.plusDays(1))
                            .scheduledTime(LocalTime.of(7, 0)).status(ScheduleStatus.SCHEDULED).build(),
                    ScheduledWorkout.builder().user(user).title("Legs & Conditioning").scheduledDate(today.plusDays(2))
                            .scheduledTime(LocalTime.of(9, 30)).status(ScheduleStatus.SCHEDULED).build()
            ));
        }

        if (sessionRepository.countByUserIdAndStatus(user.getId(), SessionStatus.COMPLETED) == 0) {
            Instant now = Instant.now();
            seedWeekSessions(user, now.minus(24, ChronoUnit.DAYS), 3, new BigDecimal("1600"));
            seedWeekSessions(user, now.minus(17, ChronoUnit.DAYS), 4, new BigDecimal("1325"));
            seedWeekSessions(user, now.minus(10, ChronoUnit.DAYS), 4, new BigDecimal("1462.50"));
            seedWeekSessions(user, now.minus(3, ChronoUnit.DAYS), 4, new BigDecimal("1605"));
        }

        if (sessionRepository.findFirstByUserIdAndStatusOrderByStartedAtDesc(user.getId(), SessionStatus.IN_PROGRESS).isEmpty()) {
            Exercise bench = findExercise("barbell-bench-press");
            Exercise row = findExercise("chest-supported-row");
            Exercise ohp = findExercise("overhead-dumbbell-press");
            Exercise pushdown = findExercise("tricep-rope-pushdown");

            if (bench != null && row != null && ohp != null && pushdown != null) {
                WorkoutSession active = WorkoutSession.builder()
                        .user(user).title("Push Hypertrophy").startedAt(Instant.now())
                        .status(SessionStatus.IN_PROGRESS).build();

                addActiveSet(active, bench, 1, new BigDecimal("80"), 8, 120, true);
                addActiveSet(active, row, 2, new BigDecimal("70"), 10, 90, true);
                addActiveSet(active, ohp, 3, new BigDecimal("26"), 10, 90, false);
                addActiveSet(active, pushdown, 4, new BigDecimal("32"), 15, 60, false);

                sessionRepository.save(active);
            }
        }
    }

    private void seedWeekSessions(User user, Instant anchor, int count, BigDecimal volumePerSession) {
        for (int i = 0; i < count; i++) {
            Instant completed = anchor.plus(i, ChronoUnit.DAYS);
            sessionRepository.save(WorkoutSession.builder()
                    .user(user)
                    .title("Training Session")
                    .startedAt(completed.minus(45, ChronoUnit.MINUTES))
                    .completedAt(completed)
                    .durationSeconds(2700)
                    .totalVolumeKg(volumePerSession)
                    .caloriesBurned(420)
                    .feelingRating(4)
                    .status(SessionStatus.COMPLETED)
                    .build());
        }
    }

    private Exercise findExercise(String slug) {
        return exerciseRepository.findBySlug(slug).orElse(null);
    }

    private void addActiveSet(WorkoutSession session, Exercise ex, int order,
                              BigDecimal weight, int reps, int restSec, boolean completed) {
        SessionExercise se = SessionExercise.builder()
                .session(session).exercise(ex).orderIndex(order).build();
        se.getSets().add(ExerciseSet.builder()
                .sessionExercise(se).setNumber(1).weightKg(weight).repsCompleted(reps)
                .restSecondsTaken(restSec).completed(completed).build());
        session.getExercises().add(se);
    }
}
