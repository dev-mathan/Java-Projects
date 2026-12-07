
package com.mathan.nimbusvault.controller;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mathan.nimbusvault.dto.response.AdminActivityLogResponse;
import com.mathan.nimbusvault.service.AdminActivityLogService;

import lombok.RequiredArgsConstructor;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/admin/activity-logs")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(
    name = "Admin Activity Logs",
    description = "ADMIN-only APIs for monitoring and reviewing user activities"
)
public class AdminActivityLogController {

    private final AdminActivityLogService adminActivityLogService;

    @Operation(
        summary = "Get all activity logs",
        description = "Retrieves recorded user activities, including login, upload, download, sharing and deletion events. ADMIN access required."
    )
    @GetMapping
    public List<AdminActivityLogResponse> getAllActivityLogs() {

        return adminActivityLogService.getAllActivityLogs();
    }
}
