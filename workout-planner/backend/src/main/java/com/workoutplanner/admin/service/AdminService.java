package com.workoutplanner.admin.service;

import com.workoutplanner.admin.dto.AdminDtos.*;
import com.workoutplanner.admin.entity.AppContent;
import com.workoutplanner.admin.entity.AuditLog;
import com.workoutplanner.admin.enums.ContentType;
import com.workoutplanner.admin.repository.AppContentRepository;
import com.workoutplanner.admin.repository.AuditLogRepository;
import com.workoutplanner.auth.entity.User;
import com.workoutplanner.auth.repository.UserRepository;
import com.workoutplanner.common.dto.PageResponse;
import com.workoutplanner.common.enums.UserRole;
import com.workoutplanner.common.enums.UserStatus;
import com.workoutplanner.common.exception.ConflictException;
import com.workoutplanner.common.exception.ResourceNotFoundException;
import com.workoutplanner.exercise.dto.ExerciseDtos.*;
import com.workoutplanner.exercise.entity.Exercise;
import com.workoutplanner.exercise.entity.WorkoutCategory;
import com.workoutplanner.exercise.enums.TrackingType;
import com.workoutplanner.exercise.repository.ExerciseRepository;
import com.workoutplanner.exercise.repository.WorkoutCategoryRepository;
import com.workoutplanner.exercise.service.ExerciseService;
import com.workoutplanner.plan.dto.PlanDtos.*;
import com.workoutplanner.plan.entity.WorkoutPlan;
import com.workoutplanner.plan.entity.WorkoutPlanDay;
import com.workoutplanner.plan.entity.WorkoutPlanExercise;
import com.workoutplanner.plan.repository.WorkoutPlanRepository;
import com.workoutplanner.plan.service.PlanService;
import com.workoutplanner.tracking.enums.SessionStatus;
import com.workoutplanner.tracking.repository.WorkoutSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepository;
    private final WorkoutCategoryRepository categoryRepository;
    private final ExerciseRepository exerciseRepository;
    private final ExerciseService exerciseService;
    private final WorkoutPlanRepository planRepository;
    private final PlanService planService;
    private final WorkoutSessionRepository sessionRepository;
    private final AppContentRepository contentRepository;
    private final AuditLogRepository auditLogRepository;

    @Transactional(readOnly = true)
    public AdminStatsResponse getStats() {
        return new AdminStatsResponse(
                userRepository.count(),
                userRepository.countByStatus(UserStatus.ACTIVE),
                exerciseRepository.countByActiveTrue(),
                categoryRepository.count(),
                planRepository.countByTemplateTrueAndActiveTrue(),
                planRepository.countByTemplateFalseAndActiveTrue(),
                sessionRepository.countByStatus(SessionStatus.COMPLETED),
                contentRepository.findByPublishedTrueOrderByPublishedAtDesc().size()
        );
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminUserResponse> listUsers(String search, UserStatus status, Pageable pageable) {
        return PageResponse.from(userRepository.searchUsers(search, status, pageable).map(this::toAdminUser));
    }

    @Transactional
    public AdminUserResponse updateUserStatus(Long actorId, Long targetUserId, UserStatus status) {
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        target.setStatus(status);
        target = userRepository.save(target);
        recordAudit(actorId, "UPDATE_USER_STATUS", "USER", targetUserId, "{\"status\":\"" + status + "\"}");
        return toAdminUser(target);
    }

    @Transactional
    public AdminUserResponse updateUserRole(Long actorId, Long targetUserId, UserRole role) {
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        target.setRole(role);
        target = userRepository.save(target);
        recordAudit(actorId, "UPDATE_USER_ROLE", "USER", targetUserId, "{\"role\":\"" + role + "\"}");
        return toAdminUser(target);
    }

    @Transactional
    public CategoryResponse createCategory(Long actorId, CategoryRequest req) {
        String slug = toSlug(req.slug() != null && !req.slug().isBlank() ? req.slug() : req.name());
        if (categoryRepository.existsByNameIgnoreCase(req.name()) || categoryRepository.existsBySlug(slug)) {
            throw new ConflictException("Category already exists");
        }
        WorkoutCategory cat = WorkoutCategory.builder()
                .name(req.name().trim())
                .slug(slug)
                .description(req.description())
                .iconName(req.iconName())
                .colorHex(req.colorHex())
                .displayOrder(req.displayOrder() != null ? req.displayOrder() : 0)
                .active(req.active() == null || req.active())
                .build();
        cat = categoryRepository.save(cat);
        recordAudit(actorId, "CREATE_CATEGORY", "WORKOUT_CATEGORY", cat.getId(), cat.getName());
        return exerciseService.toCategoryResponse(cat);
    }

    @Transactional
    public CategoryResponse updateCategory(Long actorId, Long id, CategoryRequest req) {
        WorkoutCategory cat = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        cat.setName(req.name().trim());
        if (req.slug() != null && !req.slug().isBlank()) cat.setSlug(toSlug(req.slug()));
        cat.setDescription(req.description());
        cat.setIconName(req.iconName());
        cat.setColorHex(req.colorHex());
        if (req.displayOrder() != null) cat.setDisplayOrder(req.displayOrder());
        if (req.active() != null) cat.setActive(req.active());
        cat = categoryRepository.save(cat);
        recordAudit(actorId, "UPDATE_CATEGORY", "WORKOUT_CATEGORY", cat.getId(), cat.getName());
        return exerciseService.toCategoryResponse(cat);
    }

    @Transactional
    public void deactivateCategory(Long actorId, Long id) {
        WorkoutCategory cat = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        cat.setActive(false);
        categoryRepository.save(cat);
        recordAudit(actorId, "DEACTIVATE_CATEGORY", "WORKOUT_CATEGORY", id, cat.getName());
    }

    @Transactional
    public ExerciseDetailResponse createExercise(Long actorId, ExerciseUpsertRequest req) {
        String slug = toSlug(req.slug() != null && !req.slug().isBlank() ? req.slug() : req.name());
        if (exerciseRepository.existsByNameIgnoreCase(req.name()) || exerciseRepository.existsBySlug(slug)) {
            throw new ConflictException("Exercise already exists");
        }
        WorkoutCategory category = categoryRepository.findById(req.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        User actor = userRepository.findById(actorId).orElse(null);

        Exercise ex = Exercise.builder()
                .category(category)
                .name(req.name().trim())
                .slug(slug)
                .description(req.description())
                .instructions(req.instructions())
                .primaryMuscle(req.primaryMuscle())
                .secondaryMuscles(req.secondaryMuscles())
                .equipment(req.equipment())
                .difficultyLevel(req.difficultyLevel())
                .trackingType(req.trackingType() != null ? req.trackingType() : TrackingType.WEIGHT_REPS)
                .imageUrl(req.imageUrl())
                .videoUrl(req.videoUrl())
                .caloriesPerMin(req.caloriesPerMin())
                .active(req.active() == null || req.active())
                .createdBy(actor)
                .build();
        ex = exerciseRepository.save(ex);
        recordAudit(actorId, "CREATE_EXERCISE", "EXERCISE", ex.getId(), ex.getName());
        return exerciseService.toDetailResponse(ex);
    }

    @Transactional
    public ExerciseDetailResponse updateExercise(Long actorId, Long id, ExerciseUpsertRequest req) {
        Exercise ex = exerciseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Exercise not found"));
        WorkoutCategory category = categoryRepository.findById(req.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        ex.setCategory(category);
        ex.setName(req.name().trim());
        if (req.slug() != null && !req.slug().isBlank()) ex.setSlug(toSlug(req.slug()));
        ex.setDescription(req.description());
        ex.setInstructions(req.instructions());
        ex.setPrimaryMuscle(req.primaryMuscle());
        ex.setSecondaryMuscles(req.secondaryMuscles());
        ex.setEquipment(req.equipment());
        ex.setDifficultyLevel(req.difficultyLevel());
        if (req.trackingType() != null) ex.setTrackingType(req.trackingType());
        ex.setImageUrl(req.imageUrl());
        ex.setVideoUrl(req.videoUrl());
        ex.setCaloriesPerMin(req.caloriesPerMin());
        if (req.active() != null) ex.setActive(req.active());

        ex = exerciseRepository.save(ex);
        recordAudit(actorId, "UPDATE_EXERCISE", "EXERCISE", ex.getId(), ex.getName());
        return exerciseService.toDetailResponse(ex);
    }

    @Transactional
    public void deactivateExercise(Long actorId, Long id) {
        Exercise ex = exerciseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Exercise not found"));
        ex.setActive(false);
        exerciseRepository.save(ex);
        recordAudit(actorId, "DEACTIVATE_EXERCISE", "EXERCISE", id, ex.getName());
    }

    @Transactional
    public PlanDetailResponse createTemplatePlan(Long actorId, PlanUpsertRequest req) {
        WorkoutCategory category = categoryRepository.findById(req.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        WorkoutPlan plan = WorkoutPlan.builder()
                .category(category)
                .title(req.title().trim())
                .description(req.description())
                .goalType(req.goalType())
                .difficultyLevel(req.difficultyLevel())
                .durationWeeks(req.durationWeeks())
                .daysPerWeek(req.daysPerWeek())
                .coverImageUrl(req.coverImageUrl())
                .template(true)
                .active(true)
                .build();

        applyPlanDays(plan, req.days());
        plan = planRepository.save(plan);
        recordAudit(actorId, "CREATE_PLAN_TEMPLATE", "WORKOUT_PLAN", plan.getId(), plan.getTitle());
        return planService.toDetail(plan);
    }

    @Transactional
    public PlanDetailResponse updateTemplatePlan(Long actorId, Long id, PlanUpsertRequest req) {
        WorkoutPlan plan = planRepository.findById(id)
                .filter(WorkoutPlan::isTemplate)
                .orElseThrow(() -> new ResourceNotFoundException("Plan template not found"));
        WorkoutCategory category = categoryRepository.findById(req.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        plan.setCategory(category);
        plan.setTitle(req.title().trim());
        plan.setDescription(req.description());
        plan.setGoalType(req.goalType());
        plan.setDifficultyLevel(req.difficultyLevel());
        plan.setDurationWeeks(req.durationWeeks());
        plan.setDaysPerWeek(req.daysPerWeek());
        plan.setCoverImageUrl(req.coverImageUrl());

        plan.getDays().clear();
        applyPlanDays(plan, req.days());

        plan = planRepository.save(plan);
        recordAudit(actorId, "UPDATE_PLAN_TEMPLATE", "WORKOUT_PLAN", plan.getId(), plan.getTitle());
        return planService.toDetail(plan);
    }

    @Transactional
    public void deactivateTemplatePlan(Long actorId, Long id) {
        WorkoutPlan plan = planRepository.findById(id)
                .filter(WorkoutPlan::isTemplate)
                .orElseThrow(() -> new ResourceNotFoundException("Plan template not found"));
        plan.setActive(false);
        planRepository.save(plan);
        recordAudit(actorId, "DEACTIVATE_PLAN_TEMPLATE", "WORKOUT_PLAN", id, plan.getTitle());
    }

    @Transactional(readOnly = true)
    public List<ContentResponse> listAllContents() {
        return contentRepository.findAll().stream().map(this::toContentResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ContentResponse> listPublishedContents(ContentType type) {
        List<AppContent> items = type != null
                ? contentRepository.findByPublishedTrueAndContentTypeOrderByPublishedAtDesc(type)
                : contentRepository.findByPublishedTrueOrderByPublishedAtDesc();
        return items.stream().map(this::toContentResponse).toList();
    }

    @Transactional
    public ContentResponse createContent(Long actorId, ContentUpsertRequest req) {
        String slug = toSlug(req.slug() != null && !req.slug().isBlank() ? req.slug() : req.title());
        if (contentRepository.existsBySlug(slug)) {
            throw new ConflictException("Content slug already exists");
        }
        User actor = userRepository.findById(actorId).orElse(null);
        boolean published = Boolean.TRUE.equals(req.published());
        AppContent content = AppContent.builder()
                .title(req.title().trim())
                .slug(slug)
                .contentType(req.contentType())
                .body(req.body())
                .mediaUrl(req.mediaUrl())
                .published(published)
                .publishedAt(published ? Instant.now() : null)
                .author(actor)
                .build();
        content = contentRepository.save(content);
        recordAudit(actorId, "CREATE_CONTENT", "APP_CONTENT", content.getId(), content.getTitle());
        return toContentResponse(content);
    }

    @Transactional
    public ContentResponse updateContent(Long actorId, Long id, ContentUpsertRequest req) {
        AppContent content = contentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Content not found"));
        content.setTitle(req.title().trim());
        if (req.slug() != null && !req.slug().isBlank()) content.setSlug(toSlug(req.slug()));
        content.setContentType(req.contentType());
        content.setBody(req.body());
        content.setMediaUrl(req.mediaUrl());
        if (req.published() != null) {
            content.setPublished(req.published());
            if (req.published() && content.getPublishedAt() == null) {
                content.setPublishedAt(Instant.now());
            }
        }
        content = contentRepository.save(content);
        recordAudit(actorId, "UPDATE_CONTENT", "APP_CONTENT", content.getId(), content.getTitle());
        return toContentResponse(content);
    }

    @Transactional
    public void deleteContent(Long actorId, Long id) {
        AppContent content = contentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Content not found"));
        contentRepository.delete(content);
        recordAudit(actorId, "DELETE_CONTENT", "APP_CONTENT", id, content.getTitle());
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponse> getAuditLogs(Pageable pageable) {
        return PageResponse.from(auditLogRepository.findAllByOrderByCreatedAtDesc(pageable)
                .map(a -> new AuditLogResponse(
                        a.getId(),
                        a.getActor() != null ? a.getActor().getId() : null,
                        a.getActor() != null ? a.getActor().getEmail() : null,
                        a.getAction(),
                        a.getEntityType(),
                        a.getEntityId(),
                        a.getDetailsJson(),
                        a.getCreatedAt()
                )));
    }

    private void applyPlanDays(WorkoutPlan plan, List<PlanDayCreateRequest> dayRequests) {
        for (PlanDayCreateRequest dReq : dayRequests) {
            WorkoutPlanDay day = WorkoutPlanDay.builder()
                    .plan(plan)
                    .dayNumber(dReq.dayNumber())
                    .title(dReq.title().trim())
                    .focusArea(dReq.focusArea())
                    .restDay(dReq.restDay())
                    .estimatedMinutes(dReq.estimatedMinutes())
                    .build();

            if (dReq.exercises() != null) {
                int idx = 1;
                for (PlanExerciseCreateRequest eReq : dReq.exercises()) {
                    Exercise ex = exerciseRepository.findById(eReq.exerciseId())
                            .orElseThrow(() -> new ResourceNotFoundException("Exercise not found: " + eReq.exerciseId()));
                    day.getExercises().add(WorkoutPlanExercise.builder()
                            .planDay(day)
                            .exercise(ex)
                            .orderIndex(eReq.orderIndex() != null ? eReq.orderIndex() : idx)
                            .targetSets(eReq.targetSets())
                            .targetReps(eReq.targetReps())
                            .targetDurationSec(eReq.targetDurationSec())
                            .restSeconds(eReq.restSeconds() != null ? eReq.restSeconds() : 60)
                            .notes(eReq.notes())
                            .build());
                    idx++;
                }
            }
            plan.getDays().add(day);
        }
    }

    private void recordAudit(Long actorId, String action, String entityType, Long entityId, String details) {
        User actor = actorId != null ? userRepository.findById(actorId).orElse(null) : null;
        auditLogRepository.save(AuditLog.builder()
                .actor(actor)
                .action(action)
                .entityType(entityType)
                .entityId(entityId)
                .detailsJson(details)
                .build());
    }

    private String toSlug(String input) {
        return input.trim().toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
    }

    private AdminUserResponse toAdminUser(User u) {
        return new AdminUserResponse(
                u.getId(), u.getEmail(), u.getFullName(), u.getRole(),
                u.getStatus(), u.isEmailVerified(), u.getLastLoginAt(), u.getCreatedAt()
        );
    }

    private ContentResponse toContentResponse(AppContent c) {
        return new ContentResponse(
                c.getId(), c.getTitle(), c.getSlug(), c.getContentType(),
                c.getBody(), c.getMediaUrl(), c.isPublished(), c.getPublishedAt(), c.getUpdatedAt()
        );
    }
}
