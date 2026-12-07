
package com.mathan.nimbusvault.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mathan.nimbusvault.dto.response.UserResponse;
import com.mathan.nimbusvault.entity.User;
import com.mathan.nimbusvault.service.UserService;

import lombok.RequiredArgsConstructor;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(
    name = "User Management",
    description = "APIs for retrieving authenticated user profile information"
)
public class UserController {

    private final UserService userService;

    @Operation(
        summary = "Get current user profile",
        description = "Retrieves the profile of the currently authenticated user, including user ID, name, email, role, email verification status and storage information."
    )
    @GetMapping("/me")
    public ResponseEntity<UserResponse> getCurrentUser() {

        User user = userService.getCurrentUser();

        UserResponse response = new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.getEmailVerified(),
                user.getStorageUsed(),
                user.getStorageLimit()
        );

        return ResponseEntity.ok(response);
    }
}
