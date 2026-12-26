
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

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(
    name = "Admin Management",
    description = "ADMIN-only APIs for managing users, accounts and storage quotas"
)
public class AdminController {

    private final AdminService adminService;

    // =========================================================
    // ADMIN DASHBOARD
    // =========================================================

    @Operation(
        summary = "Get admin dashboard",
        description = "Returns a welcome message for authenticated administrators."
    )
    @GetMapping("/dashboard")
    public String adminDashboard() {
        return "Welcome to NimbusVault Admin Dashboard!";
    }

    // =========================================================
    // GET ALL USERS
    // =========================================================

    @Operation(
        summary = "Get all users",
        description = "Retrieves the list of registered users in NimbusVault. ADMIN access required."
    )
    @GetMapping("/users")
    public List<AdminUserResponse> getAllUsers() {
        return adminService.getAllUsers();
    }

    // =========================================================
    // GET USER BY ID
    // =========================================================

    @Operation(
        summary = "Get user by ID",
        description = "Retrieves user details using the user's UUID. ADMIN access required."
    )
    @GetMapping("/users/{userId}")
    public AdminUserResponse getUserById(
            @Parameter(description = "UUID of the user", required = true)
            @PathVariable UUID userId) {

        return adminService.getUserById(userId);
    }

    // =========================================================
    // DISABLE USER
    // =========================================================

    @Operation(
        summary = "Disable a user",
        description = "Disables the specified user account. ADMIN access required."
    )
    @PutMapping("/users/{userId}/disable")
    public String disableUser(
            @Parameter(description = "UUID of the user to disable", required = true)
            @PathVariable UUID userId) {

        return adminService.disableUser(userId);
    }

    // =========================================================
    // ENABLE USER
    // =========================================================

    @Operation(
        summary = "Enable a user",
        description = "Enables a previously disabled user account. ADMIN access required."
    )
    @PutMapping("/users/{userId}/enable")
    public String enableUser(
            @Parameter(description = "UUID of the user to enable", required = true)
            @PathVariable UUID userId) {

        return adminService.enableUser(userId);
    }

    // =========================================================
    // CHANGE STORAGE QUOTA
    // =========================================================

    @Operation(
        summary = "Change user storage quota",
        description = "Updates the storage limit for a user. The new limit must be greater than zero and cannot be less than the user's current storage usage.",
        requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            description = "New storage quota in bytes",
            content = @Content(
                schema = @Schema(implementation = StorageQuotaRequest.class),
                examples = @ExampleObject(
                    name = "Change quota",
                    value = "{\"storageLimit\":2147483648}"
                )
            )
        )
    )
    @PutMapping("/users/{userId}/quota")
    public String changeStorageQuota(
            @Parameter(description = "UUID of the user", required = true)
            @PathVariable UUID userId,
            @Valid @RequestBody StorageQuotaRequest request) {

        return adminService.changeStorageQuota(
                userId,
                request.storageLimit());
    }

    // =========================================================
    // PROMOTE USER TO ADMIN
    // =========================================================

    @Operation(
        summary = "Promote user to ADMIN",
        description = "Promotes an enabled, email-verified USER account to ADMIN. ADMIN access required."
    )
    @PutMapping("/users/{userId}/promote")
    public String promoteUserToAdmin(
            @Parameter(description = "UUID of the user to promote", required = true)
            @PathVariable UUID userId) {

        return adminService.promoteUserToAdmin(userId);
    }
    
 // =========================================================
 // DEMOTE ADMIN TO USER
 // =========================================================

 @Operation(
     summary = "Demote ADMIN to USER",
     description = "Changes an ADMIN account to a regular USER account. ADMIN access required."
 )
 @PutMapping("/users/{userId}/demote")
 public String demoteAdminToUser(
         @Parameter(description = "UUID of the admin to demote", required = true)
         @PathVariable UUID userId) {

     return adminService.demoteAdminToUser(userId);
 }

    // =========================================================
    // STORAGE QUOTA REQUEST
    // =========================================================

    public record StorageQuotaRequest(

            @NotNull(message = "Storage limit is required")
            @Positive(message = "Storage limit must be greater than zero")
            Long storageLimit) {
    }
}
