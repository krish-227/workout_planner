package com.workoutplanner.notification.service;

import com.workoutplanner.auth.entity.User;
import com.workoutplanner.auth.repository.UserRepository;
import com.workoutplanner.common.dto.PageResponse;
import com.workoutplanner.common.exception.ResourceNotFoundException;
import com.workoutplanner.notification.dto.NotificationDtos.*;
import com.workoutplanner.notification.entity.Notification;
import com.workoutplanner.notification.entity.WorkoutReminder;
import com.workoutplanner.notification.enums.ReminderChannel;
import com.workoutplanner.notification.event.CreateNotificationEvent;
import com.workoutplanner.notification.repository.NotificationRepository;
import com.workoutplanner.notification.repository.WorkoutReminderRepository;
import com.workoutplanner.schedule.entity.ScheduledWorkout;
import com.workoutplanner.schedule.repository.ScheduledWorkoutRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final WorkoutReminderRepository reminderRepository;
    private final NotificationRepository notificationRepository;
    private final ScheduledWorkoutRepository scheduledWorkoutRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<ReminderResponse> getReminders(Long userId) {
        return reminderRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream().map(this::toReminderResponse).toList();
    }

    @Transactional
    public ReminderResponse createReminder(Long userId, ReminderRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        ScheduledWorkout sw = null;
        if (request.scheduledWorkoutId() != null) {
            sw = scheduledWorkoutRepository.findByIdAndUserId(request.scheduledWorkoutId(), userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Scheduled workout not found"));
        }

        WorkoutReminder reminder = WorkoutReminder.builder()
                .user(user)
                .scheduledWorkout(sw)
                .remindBeforeMinutes(request.remindBeforeMinutes())
                .channel(request.channel() != null ? request.channel() : ReminderChannel.IN_APP)
                .enabled(request.enabled() == null || request.enabled())
                .build();

        return toReminderResponse(reminderRepository.save(reminder));
    }

    @Transactional
    public ReminderResponse updateReminder(Long userId, Long id, ReminderRequest request) {
        WorkoutReminder reminder = reminderRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Reminder not found"));
        reminder.setRemindBeforeMinutes(request.remindBeforeMinutes());
        if (request.channel() != null) reminder.setChannel(request.channel());
        if (request.enabled() != null) reminder.setEnabled(request.enabled());
        return toReminderResponse(reminderRepository.save(reminder));
    }

    @Transactional
    public void deleteReminder(Long userId, Long id) {
        WorkoutReminder reminder = reminderRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Reminder not found"));
        reminderRepository.delete(reminder);
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> getNotifications(Long userId, Pageable pageable) {
        return PageResponse.from(notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable)
                .map(this::toNotificationResponse));
    }

    @Transactional(readOnly = true)
    public UnreadCountResponse getUnreadCount(Long userId) {
        return new UnreadCountResponse(notificationRepository.countByUserIdAndReadFalse(userId));
    }

    @Transactional
    public NotificationResponse markRead(Long userId, Long id) {
        Notification notification = notificationRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(Instant.now());
            notification = notificationRepository.save(notification);
        }
        return toNotificationResponse(notification);
    }

    @Transactional
    public void markAllRead(Long userId) {
        notificationRepository.markAllReadByUserId(userId, Instant.now());
    }

    @EventListener
    @Transactional
    public void onCreateNotification(CreateNotificationEvent event) {
        userRepository.findById(event.userId()).ifPresent(user -> {
            Notification notification = Notification.builder()
                    .user(user)
                    .type(event.type())
                    .title(event.title())
                    .message(event.message())
                    .actionUrl(event.actionUrl())
                    .build();
            notificationRepository.save(notification);
        });
    }

    private ReminderResponse toReminderResponse(WorkoutReminder r) {
        return new ReminderResponse(
                r.getId(),
                r.getScheduledWorkout() != null ? r.getScheduledWorkout().getId() : null,
                r.getScheduledWorkout() != null ? r.getScheduledWorkout().getTitle() : "Global Default",
                r.getRemindBeforeMinutes(),
                r.getChannel(),
                r.isEnabled(),
                r.getLastTriggeredAt()
        );
    }

    private NotificationResponse toNotificationResponse(Notification n) {
        return new NotificationResponse(
                n.getId(), n.getType(), n.getTitle(), n.getMessage(),
                n.getActionUrl(), n.isRead(), n.getReadAt(), n.getCreatedAt()
        );
    }
}
