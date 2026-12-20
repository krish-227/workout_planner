package com.workoutplanner.schedule.service;

import com.workoutplanner.auth.entity.User;
import com.workoutplanner.auth.repository.UserRepository;
import com.workoutplanner.common.exception.BadRequestException;
import com.workoutplanner.common.exception.ResourceNotFoundException;
import com.workoutplanner.plan.entity.WorkoutPlanDay;
import com.workoutplanner.plan.repository.WorkoutPlanDayRepository;
import com.workoutplanner.schedule.dto.ScheduleDtos.*;
import com.workoutplanner.schedule.entity.ScheduledWorkout;
import com.workoutplanner.schedule.enums.RecurrenceType;
import com.workoutplanner.schedule.enums.ScheduleStatus;
import com.workoutplanner.schedule.repository.ScheduledWorkoutRepository;
import com.workoutplanner.workout.entity.Workout;
import com.workoutplanner.workout.repository.WorkoutRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ScheduleService {

    private final ScheduledWorkoutRepository scheduledWorkoutRepository;
    private final WorkoutRepository workoutRepository;
    private final WorkoutPlanDayRepository planDayRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<ScheduleResponse> getSchedule(Long userId, LocalDate from, LocalDate to) {
        LocalDate start = from != null ? from : LocalDate.now().withDayOfMonth(1);
        LocalDate end = to != null ? to : start.plusMonths(1).minusDays(1);
        return scheduledWorkoutRepository
                .findByUserIdAndScheduledDateBetweenOrderByScheduledDateAscScheduledTimeAsc(userId, start, end)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public List<ScheduleResponse> createSchedule(Long userId, CreateScheduleRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Workout workout = null;
        if (request.workoutId() != null) {
            workout = workoutRepository.findByIdAndUserIdAndArchivedFalse(request.workoutId(), userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Workout not found"));
        }

        WorkoutPlanDay planDay = null;
        if (request.planDayId() != null) {
            planDay = planDayRepository.findById(request.planDayId())
                    .orElseThrow(() -> new ResourceNotFoundException("Plan day not found"));
        }

        String title = request.title();
        if (title == null || title.isBlank()) {
            if (workout != null) title = workout.getName();
            else if (planDay != null) title = planDay.getTitle();
            else throw new BadRequestException("Title is required when neither workoutId nor planDayId is provided");
        }

        RecurrenceType recurrence = request.recurrenceType() != null ? request.recurrenceType() : RecurrenceType.NONE;
        int weeks = request.weeksCount() != null ? request.weeksCount() : 4;
        List<ScheduledWorkout> created = new ArrayList<>();

        if (recurrence == RecurrenceType.NONE) {
            created.add(buildEntry(user, workout, planDay, title.trim(), request.scheduledDate(),
                    request.scheduledTime(), RecurrenceType.NONE, null, null, request.notes()));
        } else if (recurrence == RecurrenceType.DAILY) {
            UUID groupId = UUID.randomUUID();
            int totalDays = weeks * 7;
            for (int i = 0; i < totalDays; i++) {
                created.add(buildEntry(user, workout, planDay, title.trim(), request.scheduledDate().plusDays(i),
                        request.scheduledTime(), RecurrenceType.DAILY, null, groupId, request.notes()));
            }
        } else if (recurrence == RecurrenceType.WEEKLY) {
            UUID groupId = UUID.randomUUID();
            Set<DayOfWeek> days = (request.recurrenceDays() == null || request.recurrenceDays().isEmpty())
                    ? Set.of(request.scheduledDate().getDayOfWeek())
                    : Set.copyOf(request.recurrenceDays());
            String daysCsv = days.stream().map(d -> d.name().substring(0, 3)).sorted().collect(Collectors.joining(","));

            LocalDate cursor = request.scheduledDate();
            LocalDate end = request.scheduledDate().plusWeeks(weeks);
            while (cursor.isBefore(end)) {
                if (days.contains(cursor.getDayOfWeek())) {
                    created.add(buildEntry(user, workout, planDay, title.trim(), cursor,
                            request.scheduledTime(), RecurrenceType.WEEKLY, daysCsv, groupId, request.notes()));
                }
                cursor = cursor.plusDays(1);
            }
        }

        return scheduledWorkoutRepository.saveAll(created).stream().map(this::toResponse).toList();
    }

    @Transactional
    public ScheduleResponse updateStatus(Long userId, Long id, ScheduleStatus status) {
        ScheduledWorkout sw = scheduledWorkoutRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Scheduled workout not found"));
        sw.setStatus(status);
        return toResponse(scheduledWorkoutRepository.save(sw));
    }

    @Transactional
    public void deleteSchedule(Long userId, Long id, boolean deleteSeries) {
        ScheduledWorkout sw = scheduledWorkoutRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Scheduled workout not found"));
        if (deleteSeries && sw.getRecurrenceGroupId() != null) {
            scheduledWorkoutRepository.deleteByUserIdAndRecurrenceGroupId(userId, sw.getRecurrenceGroupId());
        } else {
            scheduledWorkoutRepository.delete(sw);
        }
    }

    private ScheduledWorkout buildEntry(User user, Workout workout, WorkoutPlanDay planDay,
                                        String title, LocalDate date, java.time.LocalTime time,
                                        RecurrenceType type, String daysCsv, UUID groupId, String notes) {
        return ScheduledWorkout.builder()
                .user(user)
                .workout(workout)
                .planDay(planDay)
                .title(title)
                .scheduledDate(date)
                .scheduledTime(time)
                .recurrenceType(type)
                .recurrenceDays(daysCsv)
                .recurrenceGroupId(groupId)
                .status(ScheduleStatus.SCHEDULED)
                .notes(notes)
                .build();
    }

    public ScheduleResponse toResponse(ScheduledWorkout s) {
        return new ScheduleResponse(
                s.getId(),
                s.getWorkout() != null ? s.getWorkout().getId() : null,
                s.getPlanDay() != null ? s.getPlanDay().getId() : null,
                s.getTitle(),
                s.getScheduledDate(),
                s.getScheduledTime(),
                s.getRecurrenceType(),
                s.getRecurrenceDays(),
                s.getRecurrenceGroupId(),
                s.getStatus(),
                s.getNotes()
        );
    }
}
