package com.workoutplanner.workout.controller;

import com.workoutplanner.common.dto.MessageResponse;
import com.workoutplanner.security.SecurityUtils;
import com.workoutplanner.workout.dto.WorkoutDtos.*;
import com.workoutplanner.workout.service.WorkoutService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/workouts")
@RequiredArgsConstructor
@Tag(name = "Custom Workouts", description = "Create and customize personal exercise routines")
public class WorkoutController {

    private final WorkoutService workoutService;

    @GetMapping
    @Operation(summary = "List current user's custom workouts")
    public List<WorkoutSummaryResponse> getMyWorkouts() {
        return workoutService.getMyWorkouts(SecurityUtils.currentUserId());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get custom workout details")
    public WorkoutDetailResponse getWorkout(@PathVariable Long id) {
        return workoutService.getWorkout(SecurityUtils.currentUserId(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a custom workout routine")
    public WorkoutDetailResponse createWorkout(@Valid @RequestBody CreateOrUpdateWorkoutRequest request) {
        return workoutService.createWorkout(SecurityUtils.currentUserId(), request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a custom workout routine")
    public WorkoutDetailResponse updateWorkout(@PathVariable Long id,
                                               @Valid @RequestBody CreateOrUpdateWorkoutRequest request) {
        return workoutService.updateWorkout(SecurityUtils.currentUserId(), id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Archive a custom workout routine")
    public MessageResponse deleteWorkout(@PathVariable Long id) {
        workoutService.deleteWorkout(SecurityUtils.currentUserId(), id);
        return MessageResponse.of("Workout deleted successfully");
    }
}
