package com.workoutplanner.admin.controller;

import com.workoutplanner.admin.dto.AdminDtos.*;
import com.workoutplanner.admin.enums.ContentType;
import com.workoutplanner.admin.service.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/contents")
@RequiredArgsConstructor
@Tag(name = "Application Content", description = "Public published fitness articles, tips, and banners")
public class ContentController {

    private final AdminService adminService;

    @GetMapping
    @Operation(summary = "List published application content")
    public List<ContentResponse> getPublishedContents(@RequestParam(required = false) ContentType type) {
        return adminService.listPublishedContents(type);
    }
}
