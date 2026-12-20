package com.workoutplanner.notification.controller;

import com.workoutplanner.common.dto.MessageResponse;
import com.workoutplanner.common.dto.PageResponse;
import com.workoutplanner.notification.dto.NotificationDtos.*;
import com.workoutplanner.notification.service.NotificationService;
import com.workoutplanner.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Reminders & Notifications", description = "Configure workout reminders and manage notification inbox")
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping("/reminders")
    @Operation(summary = "List user's workout reminders")
    public List<ReminderResponse> getReminders() {
        return notificationService.getReminders(SecurityUtils.currentUserId());
    }

    @PostMapping("/reminders")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a workout reminder")
    public ReminderResponse createReminder(@Valid @RequestBody ReminderRequest request) {
        return notificationService.createReminder(SecurityUtils.currentUserId(), request);
    }

    @PutMapping("/reminders/{id}")
    @Operation(summary = "Update a workout reminder")
    public ReminderResponse updateReminder(@PathVariable Long id, @Valid @RequestBody ReminderRequest request) {
        return notificationService.updateReminder(SecurityUtils.currentUserId(), id, request);
    }

    @DeleteMapping("/reminders/{id}")
    @Operation(summary = "Delete a workout reminder")
    public MessageResponse deleteReminder(@PathVariable Long id) {
        notificationService.deleteReminder(SecurityUtils.currentUserId(), id);
        return MessageResponse.of("Reminder deleted");
    }

    @GetMapping("/notifications")
    @Operation(summary = "Get paginated notifications")
    public PageResponse<NotificationResponse> getNotifications(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return notificationService.getNotifications(SecurityUtils.currentUserId(), PageRequest.of(page, Math.min(size, 100)));
    }

    @GetMapping("/notifications/unread-count")
    @Operation(summary = "Get unread notification count")
    public UnreadCountResponse getUnreadCount() {
        return notificationService.getUnreadCount(SecurityUtils.currentUserId());
    }

    @PatchMapping("/notifications/{id}/read")
    @Operation(summary = "Mark a notification as read")
    public NotificationResponse markRead(@PathVariable Long id) {
        return notificationService.markRead(SecurityUtils.currentUserId(), id);
    }

    @PatchMapping("/notifications/read-all")
    @Operation(summary = "Mark all notifications as read")
    public MessageResponse markAllRead() {
        notificationService.markAllRead(SecurityUtils.currentUserId());
        return MessageResponse.of("All notifications marked as read");
    }
}
