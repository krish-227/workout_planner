package com.workoutplanner.admin.dto;

import com.workoutplanner.admin.enums.ContentType;
import com.workoutplanner.common.enums.UserRole;
import com.workoutplanner.common.enums.UserStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class AdminDtos {
    private AdminDtos() {
    }

    public record AdminStatsResponse(
            long totalUsers,
            long activeUsers,
            long activeExercises,
            long totalCategories,
            long templatePlans,
            long activeUserPlans,
            long completedSessions,
            long publishedContents
    ) {}

    public record AdminUserResponse(
            Long id,
            String email,
            String fullName,
            UserRole role,
            UserStatus status,
            boolean emailVerified,
            Instant lastLoginAt,
            Instant createdAt
    ) {}

    public record UpdateUserStatusRequest(@NotNull UserStatus status) {}
    public record UpdateUserRoleRequest(@NotNull UserRole role) {}

    public record ContentUpsertRequest(
            @NotBlank @Size(max = 160) String title,
            @Size(max = 160) String slug,
            @NotNull ContentType contentType,
            @NotBlank String body,
            @Size(max = 500) String mediaUrl,
            Boolean published
    ) {}

    public record ContentResponse(
            Long id,
            String title,
            String slug,
            ContentType contentType,
            String body,
            String mediaUrl,
            boolean published,
            Instant publishedAt,
            Instant updatedAt
    ) {}

    public record AuditLogResponse(
            Long id,
            Long actorUserId,
            String actorEmail,
            String action,
            String entityType,
            Long entityId,
            String detailsJson,
            Instant createdAt
    ) {}
}
