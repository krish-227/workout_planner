package com.workoutplanner.workout.repository;

import com.workoutplanner.workout.entity.Workout;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WorkoutRepository extends JpaRepository<Workout, Long> {
    List<Workout> findByUserIdAndArchivedFalseOrderByUpdatedAtDesc(Long userId);
    Optional<Workout> findByIdAndUserIdAndArchivedFalse(Long id, Long userId);
}
