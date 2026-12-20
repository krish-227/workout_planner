package com.workoutplanner.user.service;

import com.workoutplanner.auth.entity.User;
import com.workoutplanner.auth.repository.UserRepository;
import com.workoutplanner.common.exception.ResourceNotFoundException;
import com.workoutplanner.user.dto.ProfileDtos.*;
import com.workoutplanner.user.entity.BodyMetricLog;
import com.workoutplanner.user.entity.UserProfile;
import com.workoutplanner.user.event.BodyWeightUpdatedEvent;
import com.workoutplanner.user.repository.BodyMetricLogRepository;
import com.workoutplanner.user.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final BodyMetricLogRepository bodyMetricLogRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public ProfileResponse getProfile(Long userId) {
        User user = findUser(userId);
        UserProfile profile = getOrCreateProfile(user);
        return toResponse(user, profile);
    }

    @Transactional
    public ProfileResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = findUser(userId);
        UserProfile profile = getOrCreateProfile(user);

        if (request.fullName() != null && !request.fullName().isBlank()) {
            user.setFullName(request.fullName().trim());
            userRepository.save(user);
        }
        if (request.age() != null) profile.setAge(request.age());
        if (request.gender() != null) profile.setGender(request.gender());
        if (request.heightCm() != null) profile.setHeightCm(request.heightCm());
        if (request.currentWeightKg() != null) {
            profile.setCurrentWeightKg(request.currentWeightKg());
            eventPublisher.publishEvent(new BodyWeightUpdatedEvent(userId, request.currentWeightKg()));
        }
        if (request.targetWeightKg() != null) profile.setTargetWeightKg(request.targetWeightKg());
        if (request.fitnessLevel() != null) profile.setFitnessLevel(request.fitnessLevel());
        if (request.primaryGoal() != null) profile.setPrimaryGoal(request.primaryGoal());
        if (request.preferredUnit() != null) profile.setPreferredUnit(request.preferredUnit());
        if (request.defaultRestSeconds() != null) profile.setDefaultRestSeconds(request.defaultRestSeconds());
        if (request.timezone() != null && !request.timezone().isBlank()) profile.setTimezone(request.timezone().trim());
        if (request.avatarUrl() != null) profile.setAvatarUrl(request.avatarUrl().trim());

        profile = userProfileRepository.save(profile);
        return toResponse(user, profile);
    }

    @Transactional
    public BodyMetricResponse logBodyMetric(Long userId, BodyMetricRequest request) {
        User user = findUser(userId);
        LocalDate date = request.recordedDate() != null ? request.recordedDate() : LocalDate.now();

        BodyMetricLog metric = bodyMetricLogRepository.findByUserIdAndRecordedDate(userId, date)
                .orElseGet(() -> BodyMetricLog.builder().user(user).recordedDate(date).build());

        metric.setWeightKg(request.weightKg());
        metric.setBodyFatPct(request.bodyFatPct());
        metric.setWaistCm(request.waistCm());
        metric.setNotes(request.notes());
        metric = bodyMetricLogRepository.save(metric);

        UserProfile profile = getOrCreateProfile(user);
        profile.setCurrentWeightKg(request.weightKg());
        userProfileRepository.save(profile);

        eventPublisher.publishEvent(new BodyWeightUpdatedEvent(userId, request.weightKg()));

        return toMetricResponse(metric);
    }

    @Transactional(readOnly = true)
    public List<BodyMetricResponse> getBodyMetrics(Long userId, LocalDate from, LocalDate to) {
        if (from != null && to != null) {
            return bodyMetricLogRepository.findByUserIdAndRecordedDateBetweenOrderByRecordedDateAsc(userId, from, to)
                    .stream().map(this::toMetricResponse).toList();
        }
        return bodyMetricLogRepository.findTop30ByUserIdOrderByRecordedDateDesc(userId)
                .stream().map(this::toMetricResponse).toList();
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private UserProfile getOrCreateProfile(User user) {
        return userProfileRepository.findByUserId(user.getId())
                .orElseGet(() -> userProfileRepository.save(UserProfile.builder().user(user).build()));
    }

    private ProfileResponse toResponse(User user, UserProfile p) {
        BigDecimal bmi = null;
        if (p.getHeightCm() != null && p.getCurrentWeightKg() != null
                && p.getHeightCm().compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal heightM = p.getHeightCm().divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
            bmi = p.getCurrentWeightKg().divide(heightM.multiply(heightM), 1, RoundingMode.HALF_UP);
        }
        return new ProfileResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                p.getAge(),
                p.getGender(),
                p.getHeightCm(),
                p.getCurrentWeightKg(),
                p.getTargetWeightKg(),
                bmi,
                p.getFitnessLevel(),
                p.getPrimaryGoal(),
                p.getPreferredUnit(),
                p.getDefaultRestSeconds(),
                p.getTimezone(),
                p.getAvatarUrl()
        );
    }

    private BodyMetricResponse toMetricResponse(BodyMetricLog m) {
        return new BodyMetricResponse(
                m.getId(),
                m.getRecordedDate(),
                m.getWeightKg(),
                m.getBodyFatPct(),
                m.getWaistCm(),
                m.getNotes()
        );
    }
}
