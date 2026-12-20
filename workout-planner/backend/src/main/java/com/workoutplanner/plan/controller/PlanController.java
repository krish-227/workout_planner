package com.workoutplanner.plan.controller;

import com.workoutplanner.common.dto.MessageResponse;
import com.workoutplanner.common.enums.FitnessLevel;
import com.workoutplanner.common.enums.GoalType;
import com.workoutplanner.plan.dto.PlanDtos.*;
import com.workoutplanner.plan.service.PlanService;
import com.workoutplanner.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/plans")
@RequiredArgsConstructor
@Tag(name = "Personalized Workout Plans", description = "Browse templates, get personalized recommendations, and enroll in plans")
public class PlanController {

    private final PlanService planService;

    @GetMapping("/templates")
    @Operation(summary = "List curated workout plan templates")
    public List<PlanSummaryResponse> getTemplates(
            @RequestParam(required = false) GoalType goalType,
            @RequestParam(required = false) FitnessLevel difficulty,
            @RequestParam(required = false) Long categoryId) {
        return planService.getTemplates(goalType, difficulty, categoryId);
    }

    @PostMapping("/recommend")
    @Operation(summary = "Recommend personalized workout plans based on user profile or overrides")
    public List<PlanSummaryResponse> recommend(@RequestBody(required = false) @Valid RecommendPlanRequest request) {
        return planService.recommendPlans(SecurityUtils.currentUserId(), request);
    }

    @PostMapping("/{templateId}/enroll")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Enroll in a template plan and optionally auto-schedule workouts")
    public PlanDetailResponse enroll(@PathVariable Long templateId,
                                     @RequestBody(required = false) @Valid EnrollPlanRequest request) {
        return planService.enrollInTemplate(SecurityUtils.currentUserId(), templateId, request);
    }

    @GetMapping("/my")
    @Operation(summary = "List current user's enrolled plans")
    public List<PlanSummaryResponse> getMyPlans() {
        return planService.getMyPlans(SecurityUtils.currentUserId());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get full plan details including training days and exercises")
    public PlanDetailResponse getPlanDetail(@PathVariable Long id) {
        return planService.getPlanDetail(SecurityUtils.currentUserId(), id);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Deactivate an enrolled plan")
    public MessageResponse deactivatePlan(@PathVariable Long id) {
        planService.deactivateMyPlan(SecurityUtils.currentUserId(), id);
        return MessageResponse.of("Plan deactivated successfully");
    }
}
