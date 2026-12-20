package com.workoutplanner.workout.service;

import com.workoutplanner.auth.entity.User;
import com.workoutplanner.auth.repository.UserRepository;
import com.workoutplanner.common.enums.FitnessLevel;
import com.workoutplanner.common.exception.ResourceNotFoundException;
import com.workoutplanner.exercise.entity.Exercise;
import com.workoutplanner.exercise.entity.WorkoutCategory;
import com.workoutplanner.exercise.repository.ExerciseRepository;
import com.workoutplanner.exercise.repository.WorkoutCategoryRepository;
import com.workoutplanner.workout.dto.WorkoutDtos.*;
import com.workoutplanner.workout.entity.Workout;
import com.workoutplanner.workout.entity.WorkoutExercise;
import com.workoutplanner.workout.repository.WorkoutRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class WorkoutService {

    private final WorkoutRepository workoutRepository;
    private final WorkoutCategoryRepository categoryRepository;
    private final ExerciseRepository exerciseRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<WorkoutSummaryResponse> getMyWorkouts(Long userId) {
        return workoutRepository.findByUserIdAndArchivedFalseOrderByUpdatedAtDesc(userId)
                .stream()
                .map(this::toSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public WorkoutDetailResponse getWorkout(Long userId, Long workoutId) {
        Workout workout = workoutRepository.findByIdAndUserIdAndArchivedFalse(workoutId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Workout not found"));
        return toDetail(workout);
    }

    @Transactional
    public WorkoutDetailResponse createWorkout(Long userId, CreateOrUpdateWorkoutRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        WorkoutCategory category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        Workout workout = Workout.builder()
                .user(user)
                .category(category)
                .name(request.name().trim())
                .description(request.description())
                .estimatedMinutes(request.estimatedMinutes())
                .difficultyLevel(request.difficultyLevel() != null ? request.difficultyLevel() : FitnessLevel.INTERMEDIATE)
                .build();

        applyExercises(workout, request.exercises());
        workout = workoutRepository.save(workout);
        return toDetail(workout);
    }

    @Transactional
    public WorkoutDetailResponse updateWorkout(Long userId, Long workoutId, CreateOrUpdateWorkoutRequest request) {
        Workout workout = workoutRepository.findByIdAndUserIdAndArchivedFalse(workoutId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Workout not found"));
        WorkoutCategory category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        workout.setCategory(category);
        workout.setName(request.name().trim());
        workout.setDescription(request.description());
        workout.setEstimatedMinutes(request.estimatedMinutes());
        if (request.difficultyLevel() != null) {
            workout.setDifficultyLevel(request.difficultyLevel());
        }

        workout.getExercises().clear();
        applyExercises(workout, request.exercises());

        workout = workoutRepository.save(workout);
        return toDetail(workout);
    }

    @Transactional
    public void deleteWorkout(Long userId, Long workoutId) {
        Workout workout = workoutRepository.findByIdAndUserIdAndArchivedFalse(workoutId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Workout not found"));
        workout.setArchived(true);
        workoutRepository.save(workout);
    }

    private void applyExercises(Workout workout, List<WorkoutExerciseItemRequest> items) {
        int idx = 1;
        for (WorkoutExerciseItemRequest item : items) {
            Exercise exercise = exerciseRepository.findById(item.exerciseId())
                    .orElseThrow(() -> new ResourceNotFoundException("Exercise not found: " + item.exerciseId()));
            WorkoutExercise we = WorkoutExercise.builder()
                    .workout(workout)
                    .exercise(exercise)
                    .orderIndex(item.orderIndex() != null ? item.orderIndex() : idx)
                    .targetSets(item.targetSets())
                    .targetReps(item.targetReps())
                    .targetWeightKg(item.targetWeightKg())
                    .targetDurationSec(item.targetDurationSec())
                    .restSeconds(item.restSeconds() != null ? item.restSeconds() : 60)
                    .notes(item.notes())
                    .build();
            workout.getExercises().add(we);
            idx++;
        }
    }

    private WorkoutSummaryResponse toSummary(Workout w) {
        return new WorkoutSummaryResponse(
                w.getId(),
                w.getCategory().getId(),
                w.getCategory().getName(),
                w.getName(),
                w.getDescription(),
                w.getEstimatedMinutes(),
                w.getDifficultyLevel(),
                w.getExercises().size(),
                w.getUpdatedAt()
        );
    }

    private WorkoutDetailResponse toDetail(Workout w) {
        List<WorkoutExerciseResponse> exercises = w.getExercises().stream()
                .map(we -> new WorkoutExerciseResponse(
                        we.getId(),
                        we.getExercise().getId(),
                        we.getExercise().getName(),
                        we.getExercise().getPrimaryMuscle(),
                        we.getExercise().getTrackingType(),
                        we.getExercise().getImageUrl(),
                        we.getOrderIndex(),
                        we.getTargetSets(),
                        we.getTargetReps(),
                        we.getTargetWeightKg(),
                        we.getTargetDurationSec(),
                        we.getRestSeconds(),
                        we.getNotes()
                )).toList();

        return new WorkoutDetailResponse(
                w.getId(),
                w.getCategory().getId(),
                w.getCategory().getName(),
                w.getName(),
                w.getDescription(),
                w.getEstimatedMinutes(),
                w.getDifficultyLevel(),
                exercises,
                w.getUpdatedAt()
        );
    }
}
