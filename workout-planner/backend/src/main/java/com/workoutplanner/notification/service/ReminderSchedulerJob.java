package com.workoutplanner.notification.service;

import com.workoutplanner.notification.entity.Notification;
import com.workoutplanner.notification.entity.WorkoutReminder;
import com.workoutplanner.notification.enums.NotificationType;
import com.workoutplanner.notification.enums.ReminderChannel;
import com.workoutplanner.notification.repository.NotificationRepository;
import com.workoutplanner.notification.repository.WorkoutReminderRepository;
import com.workoutplanner.schedule.entity.ScheduledWorkout;
import com.workoutplanner.schedule.enums.ScheduleStatus;
import com.workoutplanner.user.entity.UserProfile;
import com.workoutplanner.user.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class ReminderSchedulerJob {

    private final WorkoutReminderRepository reminderRepository;
    private final NotificationRepository notificationRepository;
    private final UserProfileRepository profileRepository;
    private final JavaMailSender mailSender;

    @Value("${app.mail.enabled:false}")
    private boolean mailEnabled;

    @Value("${app.mail.from:noreply@workoutplanner.local}")
    private String mailFrom;

    @Scheduled(fixedRate = 60000)
    @Transactional
    public void dispatchDueReminders() {
        List<WorkoutReminder> pending = reminderRepository.findByEnabledTrueAndLastTriggeredAtIsNull();
        Instant now = Instant.now();

        for (WorkoutReminder reminder : pending) {
            ScheduledWorkout sw = reminder.getScheduledWorkout();
            if (sw == null || sw.getStatus() != ScheduleStatus.SCHEDULED) {
                continue;
            }

            ZoneId zone = profileRepository.findByUserId(reminder.getUser().getId())
                    .map(UserProfile::getTimezone)
                    .map(tz -> {
                        try {
                            return ZoneId.of(tz);
                        } catch (Exception e) {
                            return ZoneId.of("UTC");
                        }
                    })
                    .orElse(ZoneId.of("UTC"));

            LocalTime scheduledTime = sw.getScheduledTime() != null ? sw.getScheduledTime() : LocalTime.of(9, 0);
            Instant sessionStartUtc = ZonedDateTime.of(sw.getScheduledDate(), scheduledTime, zone).toInstant();
            Instant triggerAt = sessionStartUtc.minusSeconds(reminder.getRemindBeforeMinutes() * 60L);

            if (!now.isBefore(triggerAt) && now.isBefore(sessionStartUtc.plusSeconds(3600))) {
                Notification notification = Notification.builder()
                        .user(reminder.getUser())
                        .type(NotificationType.WORKOUT_REMINDER)
                        .title("Upcoming Workout: " + sw.getTitle())
                        .message("Your scheduled workout starts in " + reminder.getRemindBeforeMinutes() + " minutes.")
                        .actionUrl("/schedule")
                        .build();
                notificationRepository.save(notification);

                if (mailEnabled && (reminder.getChannel() == ReminderChannel.EMAIL || reminder.getChannel() == ReminderChannel.ALL)) {
                    try {
                        SimpleMailMessage mail = new SimpleMailMessage();
                        mail.setFrom(mailFrom);
                        mail.setTo(reminder.getUser().getEmail());
                        mail.setSubject(notification.getTitle());
                        mail.setText(notification.getMessage());
                        mailSender.send(mail);
                    } catch (Exception ex) {
                        log.warn("Failed to send reminder email: {}", ex.getMessage());
                    }
                }

                reminder.setLastTriggeredAt(now);
                reminderRepository.save(reminder);
            }
        }
    }
}
