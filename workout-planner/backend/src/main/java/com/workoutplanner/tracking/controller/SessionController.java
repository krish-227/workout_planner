package com.workoutplanner.tracking.controller;

import com.workoutplanner.common.dto.PageResponse;
import com.workoutplanner.security.SecurityUtils;
import com.workoutplanner.tracking.dto.SessionDtos.*;
import com.workoutplanner.tracking.service.SessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/sessions")
@RequiredArgsConstructor
@Tag(name = "Workout Tracking", description = "Start workout sessions, log sets/reps/weights/rest, and view personal records")
public class SessionController {

    private final SessionService sessionService;

    @PostMapping("/start")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Start a new workout session")
    public SessionDetailResponse startSession(@RequestBody(required = false) @Valid StartSessionRequest request) {
        return sessionService.startSession(SecurityUtils.currentUserId(),
                request != null ? request : new StartSessionRequest(null, null, null, null));
    }

    @PostMapping("/{sessionId}/exercises")
    @Operation(summary = "Add an exercise to an in-progress session")
    public SessionDetailResponse addExercise(@PathVariable Long sessionId,
                                             @Valid @RequestBody AddSessionExerciseRequest request) {
        return sessionService.addExercise(SecurityUtils.currentUserId(), sessionId, request);
    }

    @PostMapping("/{sessionId}/exercises/{sessionExerciseId}/sets")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Log a completed set (reps, weight, duration, rest taken)")
    public SessionDetailResponse logSet(@PathVariable Long sessionId,
                                        @PathVariable Long sessionExerciseId,
                                        @Valid @RequestBody LogSetRequest request) {
        return sessionService.logSet(SecurityUtils.currentUserId(), sessionId, sessionExerciseId, request);
    }

    @PutMapping("/{sessionId}/sets/{setId}")
    @Operation(summary = "Update a logged set")
    public SessionDetailResponse updateSet(@PathVariable Long sessionId,
                                           @PathVariable Long setId,
                                           @Valid @RequestBody LogSetRequest request) {
        return sessionService.updateSet(SecurityUtils.currentUserId(), sessionId, setId, request);
    }

    @DeleteMapping("/{sessionId}/sets/{setId}")
    @Operation(summary = "Delete a logged set")
    public SessionDetailResponse deleteSet(@PathVariable Long sessionId, @PathVariable Long setId) {
        return sessionService.deleteSet(SecurityUtils.currentUserId(), sessionId, setId);
    }

    @PostMapping("/{sessionId}/complete")
    @Operation(summary = "Complete session, calculate volume/calories, and update PRs & goals")
    public SessionDetailResponse completeSession(@PathVariable Long sessionId,
                                                 @RequestBody(required = false) @Valid CompleteSessionRequest request) {
        return sessionService.completeSession(SecurityUtils.currentUserId(), sessionId, request);
    }

    @GetMapping("/history")
    @Operation(summary = "Get paginated workout session history")
    public PageResponse<SessionSummaryResponse> getHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return sessionService.getHistory(SecurityUtils.currentUserId(), PageRequest.of(page, Math.min(size, 100)));
    }

    @GetMapping("/{sessionId}")
    @Operation(summary = "Get full details of a workout session")
    public SessionDetailResponse getSession(@PathVariable Long sessionId) {
        return sessionService.getSession(SecurityUtils.currentUserId(), sessionId);
    }

    @GetMapping("/personal-records")
    @Operation(summary = "List user's personal records per exercise")
    public List<PersonalRecordResponse> getPersonalRecords() {
        return sessionService.getPersonalRecords(SecurityUtils.currentUserId());
    }
}
