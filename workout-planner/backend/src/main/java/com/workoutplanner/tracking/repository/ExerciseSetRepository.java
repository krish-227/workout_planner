package com.workoutplanner.tracking.repository;

import com.workoutplanner.tracking.entity.ExerciseSet;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ExerciseSetRepository extends JpaRepository<ExerciseSet, Long> {
    Optional<ExerciseSet> findByIdAndSessionExerciseSessionUserId(Long id, Long userId);
}
