package com.workoutplanner.admin.controller;

import com.workoutplanner.admin.dto.AdminDtos.*;
import com.workoutplanner.admin.service.AdminService;
import com.workoutplanner.common.dto.MessageResponse;
import com.workoutplanner.common.dto.PageResponse;
import com.workoutplanner.common.enums.UserStatus;
import com.workoutplanner.exercise.dto.ExerciseDtos.*;
import com.workoutplanner.plan.dto.PlanDtos.*;
import com.workoutplanner.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
@Tag(name = "Admin Dashboard", description = "Manage users, exercises, categories, curated plans, and app content")
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/stats")
    @Operation(summary = "Get platform-wide admin metrics")
    public AdminStatsResponse getStats() {
        return adminService.getStats();
    }

    @GetMapping("/users")
    @Operation(summary = "Search and paginate users")
    public PageResponse<AdminUserResponse> listUsers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) UserStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return adminService.listUsers(search, status, PageRequest.of(page, Math.min(size, 100)));
    }

    @PatchMapping("/users/{id}/status")
    @Operation(summary = "Activate or suspend a user account")
    public AdminUserResponse updateUserStatus(@PathVariable Long id,
                                              @Valid @RequestBody UpdateUserStatusRequest request) {
        return adminService.updateUserStatus(SecurityUtils.currentUserId(), id, request.status());
    }

    @PatchMapping("/users/{id}/role")
    @Operation(summary = "Change user role (USER / ADMIN)")
    public AdminUserResponse updateUserRole(@PathVariable Long id,
                                            @Valid @RequestBody UpdateUserRoleRequest request) {
        return adminService.updateUserRole(SecurityUtils.currentUserId(), id, request.role());
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a workout category")
    public CategoryResponse createCategory(@Valid @RequestBody CategoryRequest request) {
        return adminService.createCategory(SecurityUtils.currentUserId(), request);
    }

    @PutMapping("/categories/{id}")
    @Operation(summary = "Update a workout category")
    public CategoryResponse updateCategory(@PathVariable Long id, @Valid @RequestBody CategoryRequest request) {
        return adminService.updateCategory(SecurityUtils.currentUserId(), id, request);
    }

    @DeleteMapping("/categories/{id}")
    @Operation(summary = "Deactivate a workout category")
    public MessageResponse deactivateCategory(@PathVariable Long id) {
        adminService.deactivateCategory(SecurityUtils.currentUserId(), id);
        return MessageResponse.of("Category deactivated");
    }

    @PostMapping("/exercises")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a new exercise to the library")
    public ExerciseDetailResponse createExercise(@Valid @RequestBody ExerciseUpsertRequest request) {
        return adminService.createExercise(SecurityUtils.currentUserId(), request);
    }

    @PutMapping("/exercises/{id}")
    @Operation(summary = "Update an exercise")
    public ExerciseDetailResponse updateExercise(@PathVariable Long id,
                                                 @Valid @RequestBody ExerciseUpsertRequest request) {
        return adminService.updateExercise(SecurityUtils.currentUserId(), id, request);
    }

    @DeleteMapping("/exercises/{id}")
    @Operation(summary = "Deactivate an exercise")
    public MessageResponse deactivateExercise(@PathVariable Long id) {
        adminService.deactivateExercise(SecurityUtils.currentUserId(), id);
        return MessageResponse.of("Exercise deactivated");
    }

    @PostMapping("/plans")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a curated workout plan template")
    public PlanDetailResponse createPlanTemplate(@Valid @RequestBody PlanUpsertRequest request) {
        return adminService.createTemplatePlan(SecurityUtils.currentUserId(), request);
    }

    @PutMapping("/plans/{id}")
    @Operation(summary = "Update a curated workout plan template")
    public PlanDetailResponse updatePlanTemplate(@PathVariable Long id,
                                                 @Valid @RequestBody PlanUpsertRequest request) {
        return adminService.updateTemplatePlan(SecurityUtils.currentUserId(), id, request);
    }

    @DeleteMapping("/plans/{id}")
    @Operation(summary = "Deactivate a curated workout plan template")
    public MessageResponse deactivatePlanTemplate(@PathVariable Long id) {
        adminService.deactivateTemplatePlan(SecurityUtils.currentUserId(), id);
        return MessageResponse.of("Plan template deactivated");
    }

    @GetMapping("/contents")
    @Operation(summary = "List all application content (draft and published)")
    public List<ContentResponse> listAllContents() {
        return adminService.listAllContents();
    }

    @PostMapping("/contents")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create application content (article, tip, banner, FAQ)")
    public ContentResponse createContent(@Valid @RequestBody ContentUpsertRequest request) {
        return adminService.createContent(SecurityUtils.currentUserId(), request);
    }

    @PutMapping("/contents/{id}")
    @Operation(summary = "Update application content")
    public ContentResponse updateContent(@PathVariable Long id, @Valid @RequestBody ContentUpsertRequest request) {
        return adminService.updateContent(SecurityUtils.currentUserId(), id, request);
    }

    @DeleteMapping("/contents/{id}")
    @Operation(summary = "Delete application content")
    public MessageResponse deleteContent(@PathVariable Long id) {
        adminService.deleteContent(SecurityUtils.currentUserId(), id);
        return MessageResponse.of("Content deleted");
    }

    @GetMapping("/audit-logs")
    @Operation(summary = "View admin audit logs")
    public PageResponse<AuditLogResponse> getAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return adminService.getAuditLogs(PageRequest.of(page, Math.min(size, 100)));
    }
}
