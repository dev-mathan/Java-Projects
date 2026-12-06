
package com.mathan.nimbusvault.controller;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mathan.nimbusvault.dto.response.AdminActivityLogResponse;
import com.mathan.nimbusvault.service.AdminActivityLogService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/admin/activity-logs")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminActivityLogController {

    private final AdminActivityLogService adminActivityLogService;

    @GetMapping
    public List<AdminActivityLogResponse> getAllActivityLogs() {

        return adminActivityLogService.getAllActivityLogs();
    }
}
