
package com.mathan.nimbusvault.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mathan.nimbusvault.dto.response.DashboardStatsResponse;
import com.mathan.nimbusvault.service.DashboardService;

import lombok.RequiredArgsConstructor;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
@Tag(
    name = "Dashboard",
    description = "APIs for retrieving user dashboard statistics"
)
public class DashboardController {

    private final DashboardService dashboardService;

    @Operation(
        summary = "Get dashboard statistics",
        description = "Retrieves dashboard statistics for the authenticated user, including total files, storage used and shared file count."
    )
    @GetMapping("/stats")
    public DashboardStatsResponse getDashboardStats(
            Authentication authentication) {

        return dashboardService.getDashboardStats(
                authentication.getName()
        );
    }
}
