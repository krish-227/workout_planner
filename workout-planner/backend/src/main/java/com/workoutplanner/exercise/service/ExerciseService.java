package com.workoutplanner.exercise.service;

import com.workoutplanner.common.dto.PageResponse;
import com.workoutplanner.common.enums.FitnessLevel;
import com.workoutplanner.common.exception.ResourceNotFoundException;
import com.workoutplanner.exercise.dto.ExerciseDtos.*;
import com.workoutplanner.exercise.entity.Exercise;
import com.workoutplanner.exercise.entity.WorkoutCategory;
import com.workoutplanner.exercise.enums.EquipmentType;
import com.workoutplanner.exercise.enums.MuscleGroup;
import com.workoutplanner.exercise.repository.ExerciseRepository;
import com.workoutplanner.exercise.repository.WorkoutCategoryRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ExerciseService {

    private final ExerciseRepository exerciseRepository;
    private final WorkoutCategoryRepository categoryRepository;

    @Transactional(readOnly = true)
    public List<CategoryResponse> getActiveCategories() {
        return categoryRepository.findByActiveTrueOrderByDisplayOrderAscNameAsc()
                .stream()
                .map(this::toCategoryResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponse getCategoryBySlug(String slug) {
        WorkoutCategory category = categoryRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + slug));
        return toCategoryResponse(category);
    }

    @Transactional(readOnly = true)
    public PageResponse<ExerciseSummaryResponse> searchExercises(
            Long categoryId,
            MuscleGroup primaryMuscle,
            EquipmentType equipment,
            FitnessLevel difficulty,
            String search,
            Pageable pageable) {

        Specification<Exercise> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isTrue(root.get("active")));

            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }
            if (primaryMuscle != null) {
                predicates.add(cb.equal(root.get("primaryMuscle"), primaryMuscle));
            }
            if (equipment != null) {
                predicates.add(cb.equal(root.get("equipment"), equipment));
            }
            if (difficulty != null) {
                predicates.add(cb.equal(root.get("difficultyLevel"), difficulty));
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<ExerciseSummaryResponse> page = exerciseRepository.findAll(spec, pageable)
                .map(this::toSummaryResponse);
        return PageResponse.from(page);
    }

    @Transactional(readOnly = true)
    public ExerciseDetailResponse getExercise(Long id) {
        Exercise ex = exerciseRepository.findById(id)
                .filter(Exercise::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Exercise not found"));
        return toDetailResponse(ex);
    }

    public CategoryResponse toCategoryResponse(WorkoutCategory c) {
        return new CategoryResponse(
                c.getId(), c.getName(), c.getSlug(), c.getDescription(),
                c.getIconName(), c.getColorHex(), c.getDisplayOrder(), c.isActive()
        );
    }

    public ExerciseSummaryResponse toSummaryResponse(Exercise e) {
        return new ExerciseSummaryResponse(
                e.getId(),
                e.getCategory().getId(),
                e.getCategory().getName(),
                e.getCategory().getSlug(),
                e.getName(),
                e.getSlug(),
                e.getPrimaryMuscle(),
                e.getEquipment(),
                e.getDifficultyLevel(),
                e.getTrackingType(),
                e.getImageUrl(),
                e.getCaloriesPerMin()
        );
    }

    public ExerciseDetailResponse toDetailResponse(Exercise e) {
        return new ExerciseDetailResponse(
                e.getId(),
                e.getCategory().getId(),
                e.getCategory().getName(),
                e.getCategory().getSlug(),
                e.getName(),
                e.getSlug(),
                e.getDescription(),
                e.getInstructions(),
                e.getPrimaryMuscle(),
                e.getSecondaryMuscles(),
                e.getEquipment(),
                e.getDifficultyLevel(),
                e.getTrackingType(),
                e.getImageUrl(),
                e.getVideoUrl(),
                e.getCaloriesPerMin(),
                e.isActive()
        );
    }
}
