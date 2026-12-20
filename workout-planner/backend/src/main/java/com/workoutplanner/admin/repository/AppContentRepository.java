package com.workoutplanner.admin.repository;

import com.workoutplanner.admin.entity.AppContent;
import com.workoutplanner.admin.enums.ContentType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AppContentRepository extends JpaRepository<AppContent, Long> {
    List<AppContent> findByPublishedTrueOrderByPublishedAtDesc();
    List<AppContent> findByPublishedTrueAndContentTypeOrderByPublishedAtDesc(ContentType contentType);
    boolean existsBySlug(String slug);
}
