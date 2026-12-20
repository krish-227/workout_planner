package com.workoutplanner.exercise.repository;

import com.workoutplanner.exercise.entity.Exercise;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface ExerciseRepository extends JpaRepository<Exercise, Long>, JpaSpecificationExecutor<Exercise> {
    Optional<Exercise> findBySlug(String slug);
    Optional<Exercise> findByNameIgnoreCase(String name);
    java.util.List<Exercise> findByActiveTrueOrderByIdAsc();
    boolean existsByNameIgnoreCase(String name);
    boolean existsBySlug(String slug);
    long countByActiveTrue();
}
