
package com.mathan.nimbusvault.controller;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mathan.nimbusvault.dto.response.AdminUserResponse;
import com.mathan.nimbusvault.service.AdminService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/dashboard")
    public String adminDashboard() {
        return "Welcome to NimbusVault Admin Dashboard!";
    }

    @GetMapping("/users")
    public List<AdminUserResponse> getAllUsers() {
        return adminService.getAllUsers();
    }

    @GetMapping("/users/{userId}")
    public AdminUserResponse getUserById(@PathVariable UUID userId) {
        return adminService.getUserById(userId);
    }

    @PutMapping("/users/{userId}/disable")
    public String disableUser(@PathVariable UUID userId) {
        return adminService.disableUser(userId);
    }

    @PutMapping("/users/{userId}/enable")
    public String enableUser(@PathVariable UUID userId) {
        return adminService.enableUser(userId);
    }

    @PutMapping("/users/{userId}/quota")
    public String changeStorageQuota(
            @PathVariable UUID userId,
            @Valid @RequestBody StorageQuotaRequest request) {

        return adminService.changeStorageQuota(
                userId,
                request.storageLimit());
    }

    public record StorageQuotaRequest(
            @NotNull(message = "Storage limit is required")
            @Positive(message = "Storage limit must be greater than zero")
            Long storageLimit) {
    }
}
