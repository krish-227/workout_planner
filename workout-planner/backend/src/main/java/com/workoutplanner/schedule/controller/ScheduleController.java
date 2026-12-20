package com.workoutplanner.schedule.controller;

import com.workoutplanner.common.dto.MessageResponse;
import com.workoutplanner.schedule.dto.ScheduleDtos.*;
import com.workoutplanner.schedule.service.ScheduleService;
import com.workoutplanner.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/schedule")
@RequiredArgsConstructor
@Tag(name = "Workout Scheduling", description = "Schedule daily and weekly workout routines")
public class ScheduleController {

    private final ScheduleService scheduleService;

    @GetMapping
    @Operation(summary = "Get scheduled workouts for a date range")
    public List<ScheduleResponse> getSchedule(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return scheduleService.getSchedule(SecurityUtils.currentUserId(), from, to);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a single or recurring scheduled workout")
    public List<ScheduleResponse> createSchedule(@Valid @RequestBody CreateScheduleRequest request) {
        return scheduleService.createSchedule(SecurityUtils.currentUserId(), request);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Update scheduled workout status (COMPLETED, SKIPPED, MISSED)")
    public ScheduleResponse updateStatus(@PathVariable Long id,
                                         @Valid @RequestBody UpdateScheduleStatusRequest request) {
        return scheduleService.updateStatus(SecurityUtils.currentUserId(), id, request.status());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a scheduled workout or its recurring series")
    public MessageResponse deleteSchedule(@PathVariable Long id,
                                          @RequestParam(defaultValue = "false") boolean deleteSeries) {
        scheduleService.deleteSchedule(SecurityUtils.currentUserId(), id, deleteSeries);
        return MessageResponse.of("Scheduled workout removed");
    }
}
