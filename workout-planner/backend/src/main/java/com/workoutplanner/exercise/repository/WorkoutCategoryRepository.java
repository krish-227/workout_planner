package com.workoutplanner.exercise.repository;

import com.workoutplanner.exercise.entity.WorkoutCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WorkoutCategoryRepository extends JpaRepository<WorkoutCategory, Long> {
    List<WorkoutCategory> findByActiveTrueOrderByDisplayOrderAscNameAsc();
    Optional<WorkoutCategory> findBySlug(String slug);
    boolean existsBySlug(String slug);
    boolean existsByNameIgnoreCase(String name);
}
