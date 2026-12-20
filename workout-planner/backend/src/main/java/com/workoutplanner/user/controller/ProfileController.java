package com.workoutplanner.user.controller;

import com.workoutplanner.security.SecurityUtils;
import com.workoutplanner.user.dto.ProfileDtos.*;
import com.workoutplanner.user.service.ProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/profile")
@RequiredArgsConstructor
@Tag(name = "User Profile", description = "Manage user profile, fitness preferences, and body metrics")
public class ProfileController {

    private final ProfileService profileService;

    @GetMapping
    @Operation(summary = "Get current user's profile")
    public ProfileResponse getProfile() {
        return profileService.getProfile(SecurityUtils.currentUserId());
    }

    @PutMapping
    @Operation(summary = "Update current user's profile")
    public ProfileResponse updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return profileService.updateProfile(SecurityUtils.currentUserId(), request);
    }

    @PostMapping("/body-metrics")
    @Operation(summary = "Log or update daily weight and body measurements")
    public BodyMetricResponse logBodyMetric(@Valid @RequestBody BodyMetricRequest request) {
        return profileService.logBodyMetric(SecurityUtils.currentUserId(), request);
    }

    @GetMapping("/body-metrics")
    @Operation(summary = "List body metric logs")
    public List<BodyMetricResponse> getBodyMetrics(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return profileService.getBodyMetrics(SecurityUtils.currentUserId(), from, to);
    }
}
