package com.workoutplanner.goal.controller;

import com.workoutplanner.common.dto.MessageResponse;
import com.workoutplanner.goal.dto.GoalDtos.*;
import com.workoutplanner.goal.service.GoalService;
import com.workoutplanner.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/goals")
@RequiredArgsConstructor
@Tag(name = "Fitness Goals", description = "Manage goals for weight loss, muscle gain, strength, and endurance")
public class GoalController {

    private final GoalService goalService;

    @GetMapping
    @Operation(summary = "List user's fitness goals with progress percentages")
    public List<GoalResponse> getGoals() {
        return goalService.getGoals(SecurityUtils.currentUserId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new fitness goal")
    public GoalResponse createGoal(@Valid @RequestBody CreateGoalRequest request) {
        return goalService.createGoal(SecurityUtils.currentUserId(), request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a fitness goal")
    public GoalResponse updateGoal(@PathVariable Long id, @Valid @RequestBody UpdateGoalRequest request) {
        return goalService.updateGoal(SecurityUtils.currentUserId(), id, request);
    }

    @PatchMapping("/{id}/progress")
    @Operation(summary = "Update current progress value for a goal")
    public GoalResponse updateProgress(@PathVariable Long id,
                                       @Valid @RequestBody UpdateGoalProgressRequest request) {
        return goalService.updateProgress(SecurityUtils.currentUserId(), id, request.currentValue());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a fitness goal")
    public MessageResponse deleteGoal(@PathVariable Long id) {
        goalService.deleteGoal(SecurityUtils.currentUserId(), id);
        return MessageResponse.of("Goal deleted successfully");
    }
}
