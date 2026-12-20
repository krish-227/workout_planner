package com.workoutplanner.exercise.controller;

import com.workoutplanner.exercise.dto.ExerciseDtos.CategoryResponse;
import com.workoutplanner.exercise.service.ExerciseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
@Tag(name = "Workout Categories", description = "Browse workout categories (Strength, Cardio, Flexibility, Weight Loss)")
public class CategoryController {

    private final ExerciseService exerciseService;

    @GetMapping
    @Operation(summary = "List all active workout categories")
    public List<CategoryResponse> listCategories() {
        return exerciseService.getActiveCategories();
    }

    @GetMapping("/{slug}")
    @Operation(summary = "Get category details by slug")
    public CategoryResponse getBySlug(@PathVariable String slug) {
        return exerciseService.getCategoryBySlug(slug);
    }
}
