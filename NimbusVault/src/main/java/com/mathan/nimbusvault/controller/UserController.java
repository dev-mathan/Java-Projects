
package com.mathan.nimbusvault.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mathan.nimbusvault.dto.response.UserLookupResponse;
import com.mathan.nimbusvault.dto.response.UserResponse;
import com.mathan.nimbusvault.entity.User;
import com.mathan.nimbusvault.service.UserService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(
    name = "User Management",
    description = "APIs for retrieving user information"
)
public class UserController {

    private final UserService userService;

    @Operation(
        summary = "Get current user profile",
        description = "Retrieves the profile of the currently authenticated user."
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

    @Operation(
        summary = "Find user by email",
        description = "Finds a registered user by email for file sharing."
    )
    @GetMapping("/lookup")
    public ResponseEntity<UserLookupResponse> findUserByEmail(
            @RequestParam String email) {

        UserLookupResponse response =
                userService.findUserByEmail(email);

        return ResponseEntity.ok(response);
    }
}
