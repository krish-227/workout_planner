package com.workoutplanner.exercise.controller;

import com.workoutplanner.common.dto.PageResponse;
import com.workoutplanner.common.enums.FitnessLevel;
import com.workoutplanner.exercise.dto.ExerciseDtos.*;
import com.workoutplanner.exercise.enums.EquipmentType;
import com.workoutplanner.exercise.enums.MuscleGroup;
import com.workoutplanner.exercise.service.ExerciseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/exercises")
@RequiredArgsConstructor
@Tag(name = "Exercise Library", description = "Browse and filter exercises with instructions and videos")
public class ExerciseController {

    private final ExerciseService exerciseService;

    @GetMapping
    @Operation(summary = "Search and filter exercise library")
    public PageResponse<ExerciseSummaryResponse> searchExercises(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) MuscleGroup primaryMuscle,
            @RequestParam(required = false) EquipmentType equipment,
            @RequestParam(required = false) FitnessLevel difficulty,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return exerciseService.searchExercises(
                categoryId, primaryMuscle, equipment, difficulty, q,
                PageRequest.of(page, Math.min(size, 100), Sort.by("name").ascending())
        );
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get full exercise details, instructions, image, and video")
    public ExerciseDetailResponse getExercise(@PathVariable Long id) {
        return exerciseService.getExercise(id);
    }
}
