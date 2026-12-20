package com.workoutplanner.adapter.controller;

import com.workoutplanner.adapter.dto.FrontendAdapterDtos.*;
import com.workoutplanner.adapter.service.FrontendAdapterService;
import com.workoutplanner.auth.dto.AuthDtos.LoginRequest;
import com.workoutplanner.auth.dto.AuthDtos.RefreshRequest;
import com.workoutplanner.auth.dto.AuthDtos.RegisterRequest;
import com.workoutplanner.common.dto.MessageResponse;
import com.workoutplanner.security.SecurityUtils;
import com.workoutplanner.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Frontend Compatibility API", description = "REST endpoints matching client/src/api/workoutApi.js")
public class FrontendAdapterController {

    private final FrontendAdapterService adapterService;

    @PostMapping("/auth/login")
    @Operation(summary = "Login returning { token, refreshToken, user }")
    public FrontendAuthResponse login(@Valid @RequestBody LoginRequest request) {
        return adapterService.login(request);
    }

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register returning { token, refreshToken, user }")
    public FrontendAuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return adapterService.register(request);
    }

    @PostMapping("/auth/refresh")
    @Operation(summary = "Refresh JWT access token")
    public FrontendAuthResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return adapterService.refresh(request);
    }

    @GetMapping("/progress/summary")
    @Operation(summary = "Get KPI totals and 4-week volumeData")
    public ProgressSummaryResponse getProgressSummary() {
        return adapterService.getProgressSummary(SecurityUtils.currentUserId());
    }

    @GetMapping("/exercises")
    @Operation(summary = "Get exercises filtered by muscle group")
    public List<FrontendExerciseResponse> getExercises(@RequestParam(required = false, defaultValue = "All") String group) {
        return adapterService.getExercises(group);
    }

    @GetMapping("/plans")
    @Operation(summary = "Get available training plans")
    public List<FrontendPlanResponse> getPlans() {
        return adapterService.getPlans(resolveOptionalUserId());
    }

    @PostMapping("/plans/activate")
    @Operation(summary = "Activate a training plan by planId")
    public ActivatePlanResponse activatePlan(@Valid @RequestBody ActivatePlanRequest request) {
        return adapterService.activatePlan(SecurityUtils.currentUserId(), request.planId());
    }

    @GetMapping("/workouts/custom")
    @Operation(summary = "List user's custom workouts")
    public List<CustomWorkoutResponse> getCustomWorkouts() {
        return adapterService.getCustomWorkouts(SecurityUtils.currentUserId());
    }

    @PostMapping("/workouts/custom")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Save or update a custom workout built in Studio")
    public CustomWorkoutResponse saveCustomWorkout(@Valid @RequestBody SaveCustomWorkoutRequest request) {
        return adapterService.saveCustomWorkout(SecurityUtils.currentUserId(), request);
    }

    @DeleteMapping("/workouts/custom/{id}")
    @Operation(summary = "Delete a custom workout")
    public MessageResponse deleteCustomWorkout(@PathVariable Long id) {
        adapterService.deleteCustomWorkout(SecurityUtils.currentUserId(), id);
        return MessageResponse.of("Custom workout deleted");
    }

    @GetMapping("/sessions/active")
    @Operation(summary = "Get active session sets")
    public List<ActiveSetResponse> getActiveSets() {
        return adapterService.getActiveSession(SecurityUtils.currentUserId()).sets();
    }

    @GetMapping("/sessions/active/detail")
    @Operation(summary = "Get active session metadata and sets")
    public ActiveSessionResponse getActiveSessionDetail() {
        return adapterService.getActiveSession(SecurityUtils.currentUserId());
    }

    @PostMapping("/sessions/active/start")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Start a new active workout session from a custom workout or exercise list")
    public ActiveSessionResponse startActiveSession(@RequestBody(required = false) StartActiveSessionRequest request) {
        return adapterService.startActiveSession(SecurityUtils.currentUserId(), request);
    }

    @PostMapping("/sessions/active/sets")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add an exercise set to the active session")
    public ActiveSetResponse addActiveSet(@Valid @RequestBody AddActiveSetRequest request) {
        return adapterService.addSetToActiveSession(SecurityUtils.currentUserId(), request);
    }

    @PatchMapping("/sessions/active/sets/{setId}")
    @Operation(summary = "Toggle set completion in active session")
    public ActiveSetResponse toggleSet(@PathVariable Long setId, @Valid @RequestBody ToggleSetRequest request) {
        return adapterService.toggleActiveSet(SecurityUtils.currentUserId(), setId, request.done());
    }

    @DeleteMapping("/sessions/active/sets/{setId}")
    @Operation(summary = "Remove a set from the active session")
    public MessageResponse removeActiveSet(@PathVariable Long setId) {
        adapterService.removeSetFromActiveSession(SecurityUtils.currentUserId(), setId);
        return MessageResponse.of("Set removed");
    }

    @PostMapping("/sessions/active/complete")
    @Operation(summary = "Complete active workout session and update progress & goals")
    public ProgressSummaryResponse completeActiveSession(@RequestBody(required = false) CompleteActiveSessionRequest request) {
        return adapterService.completeActiveSession(SecurityUtils.currentUserId(), request);
    }

    @GetMapping("/goals")
    @Operation(summary = "Get performance goals")
    public List<FrontendGoalResponse> getGoals() {
        return adapterService.getGoals(SecurityUtils.currentUserId());
    }

    @PostMapping("/goals")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a performance goal")
    public FrontendGoalResponse createGoal(@Valid @RequestBody CreateFrontendGoalRequest request) {
        return adapterService.createGoal(SecurityUtils.currentUserId(), request);
    }

    @PatchMapping("/goals/{goalId}")
    @Operation(summary = "Update a performance goal")
    public FrontendGoalResponse updateGoal(@PathVariable Long goalId, @RequestBody PatchGoalRequest request) {
        return adapterService.patchGoal(SecurityUtils.currentUserId(), goalId, request);
    }

    @DeleteMapping("/goals/{goalId}")
    @Operation(summary = "Delete a performance goal")
    public MessageResponse deleteGoal(@PathVariable Long goalId) {
        adapterService.deleteGoal(SecurityUtils.currentUserId(), goalId);
        return MessageResponse.of("Goal deleted");
    }

    @GetMapping("/reminders")
    @Operation(summary = "Get user reminders")
    public List<FrontendReminderResponse> getReminders() {
        return adapterService.getReminders(SecurityUtils.currentUserId());
    }

    @PostMapping("/reminders")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a reminder")
    public FrontendReminderResponse createReminder(@Valid @RequestBody CreateFrontendReminderRequest request) {
        return adapterService.createReminder(SecurityUtils.currentUserId(), request);
    }

    @PatchMapping("/reminders/{reminderId}")
    @Operation(summary = "Enable or disable a reminder")
    public FrontendReminderResponse toggleReminder(@PathVariable Long reminderId,
                                                   @Valid @RequestBody ToggleReminderRequest request) {
        return adapterService.toggleReminder(SecurityUtils.currentUserId(), reminderId, request.enabled());
    }

    @DeleteMapping("/reminders/{reminderId}")
    @Operation(summary = "Delete a reminder")
    public MessageResponse deleteReminder(@PathVariable Long reminderId) {
        adapterService.deleteReminder(SecurityUtils.currentUserId(), reminderId);
        return MessageResponse.of("Reminder deleted");
    }

    @GetMapping("/schedule")
    @Operation(summary = "Get weekly schedule items")
    public List<FrontendScheduleItem> getSchedule() {
        return adapterService.getSchedule(SecurityUtils.currentUserId());
    }

    @PostMapping("/schedule")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a workout to the schedule")
    public FrontendScheduleItem createSchedule(@Valid @RequestBody CreateFrontendScheduleRequest request) {
        return adapterService.createSchedule(SecurityUtils.currentUserId(), request);
    }

    @PatchMapping("/schedule/{scheduleId}/status")
    @Operation(summary = "Update schedule item status")
    public FrontendScheduleItem updateScheduleStatus(@PathVariable Long scheduleId,
                                                     @Valid @RequestBody UpdateFrontendScheduleStatusRequest request) {
        return adapterService.updateScheduleStatus(SecurityUtils.currentUserId(), scheduleId, request.status());
    }

    @DeleteMapping("/schedule/{scheduleId}")
    @Operation(summary = "Delete a scheduled workout")
    public MessageResponse deleteSchedule(@PathVariable Long scheduleId) {
        adapterService.deleteSchedule(SecurityUtils.currentUserId(), scheduleId);
        return MessageResponse.of("Schedule item removed");
    }

    @GetMapping("/diet/summary")
    @Operation(summary = "Get daily diet and macro summary")
    public FrontendDietSummary getDietSummary() {
        return adapterService.getDietSummary(SecurityUtils.currentUserId());
    }

    @PostMapping("/diet/meals")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Log a meal and return updated daily summary")
    public FrontendDietSummary logMeal(@Valid @RequestBody LogFrontendMealRequest request) {
        return adapterService.logMeal(SecurityUtils.currentUserId(), request);
    }

    @DeleteMapping("/diet/meals/{mealId}")
    @Operation(summary = "Delete a meal log and return updated daily summary")
    public FrontendDietSummary deleteMeal(@PathVariable Long mealId) {
        return adapterService.deleteMeal(SecurityUtils.currentUserId(), mealId);
    }

    @PostMapping("/diet/water")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Log water intake and return updated daily summary")
    public FrontendDietSummary logWater(@Valid @RequestBody LogFrontendWaterRequest request) {
        return adapterService.logWater(SecurityUtils.currentUserId(), request);
    }

    @GetMapping("/profile")
    @Operation(summary = "Get member profile summary")
    public FrontendProfileResponse getProfile() {
        return adapterService.getProfile(SecurityUtils.currentUserId());
    }

    @PutMapping("/profile")
    @Operation(summary = "Update member profile settings")
    public FrontendProfileResponse updateProfile(@RequestBody UpdateFrontendProfileRequest request) {
        return adapterService.updateProfile(SecurityUtils.currentUserId(), request);
    }

    private Long resolveOptionalUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserPrincipal principal) {
            return principal.getId();
        }
        return null;
    }
}
