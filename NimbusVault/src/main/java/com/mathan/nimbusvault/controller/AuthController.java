
package com.mathan.nimbusvault.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mathan.nimbusvault.dto.request.ChangePasswordRequest;
import com.mathan.nimbusvault.dto.request.CheckEmailRequest;
import com.mathan.nimbusvault.dto.request.LoginRequest;
import com.mathan.nimbusvault.dto.request.RefreshTokenRequest;
import com.mathan.nimbusvault.dto.request.RegisterRequest;
import com.mathan.nimbusvault.dto.request.ResendEmailVerificationRequest;
import com.mathan.nimbusvault.dto.request.ResetPasswordRequest;
import com.mathan.nimbusvault.dto.request.VerifyMobileOtpRequest;
import com.mathan.nimbusvault.dto.request.VerifyMobileRequest;
import com.mathan.nimbusvault.dto.request.VerifyPasswordResetOtpRequest;
import com.mathan.nimbusvault.dto.response.AuthResponse;
import com.mathan.nimbusvault.service.AuthService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(
        summary = "Register a new user",
        description = "Creates a new NimbusVault user account."
    )
    @PostMapping("/register")
    public ResponseEntity<String> register(
            @Valid @RequestBody RegisterRequest request) {

        authService.register(request);

        return ResponseEntity.ok("User registered successfully");
    }

    @Operation(
        summary = "User login",
        description = "Authenticates a user and returns access and refresh tokens."
    )
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request) {

        AuthResponse response = authService.login(request);

        return ResponseEntity.ok(response);
    }

    @Operation(
        summary = "Refresh access token",
        description = "Generates a new access token using a valid refresh token."
    )
    @PostMapping("/refresh-token")
    public ResponseEntity<AuthResponse> refreshToken(
            @Valid @RequestBody RefreshTokenRequest request) {

        AuthResponse response = authService.refreshAccessToken(request);

        return ResponseEntity.ok(response);
    }

    @Operation(
        summary = "User logout",
        description = "Logs out the authenticated user and invalidates the refresh token."
    )
    @PostMapping("/logout")
    public ResponseEntity<String> logout(
            @Valid @RequestBody RefreshTokenRequest request,
            Authentication authentication) {

        String email = authentication.getName();

        authService.logout(request, email);

        return ResponseEntity.ok("Logged out successfully");
    }

    @Operation(
        summary = "Check email for password recovery",
        description = "Checks whether the supplied email belongs to an existing account."
    )
    @PostMapping("/forgot-password/check-email")
    public ResponseEntity<String> checkEmail(
            @Valid @RequestBody CheckEmailRequest request) {

        return ResponseEntity.ok(authService.checkEmail(request));
    }

    @Operation(
        summary = "Verify mobile number",
        description = "Verifies the user's mobile number and generates a password-reset OTP."
    )
    @PostMapping("/forgot-password/verify-mobile")
    public ResponseEntity<String> verifyMobileAndGenerateOtp(
            @Valid @RequestBody VerifyMobileRequest request) {

        return ResponseEntity.ok(
                authService.verifyMobileAndGenerateOtp(request));
    }

    @Operation(
        summary = "Verify mobile OTP",
        description = "Validates the OTP sent to the user's mobile number."
    )
    @PostMapping("/verify-mobile-otp")
    public ResponseEntity<String> verifyMobileOtp(
            @Valid @RequestBody VerifyMobileOtpRequest request) {

        return ResponseEntity.ok(authService.verifyMobileOtp(request));
    }

    @Operation(
        summary = "Verify password reset OTP",
        description = "Validates the OTP required to continue the password-reset process."
    )
    @PostMapping("/forgot-password/verify-otp")
    public ResponseEntity<String> verifyPasswordResetOtp(
            @Valid @RequestBody VerifyPasswordResetOtpRequest request) {

        return ResponseEntity.ok(
                authService.verifyPasswordResetOtp(request));
    }

    @Operation(
        summary = "Reset password",
        description = "Sets a new password after successful password-reset verification."
    )
    @PostMapping("/reset-password")
    public ResponseEntity<String> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {

        return ResponseEntity.ok(authService.resetPassword(request));
    }

    @Operation(
        summary = "Change password",
        description = "Changes the password of the currently authenticated user."
    )
    @PostMapping("/change-password")
    public ResponseEntity<String> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            Authentication authentication) {

        String email = authentication.getName();

        String response = authService.changePassword(request, email);

        return ResponseEntity.ok(response);
    }

    @Operation(
        summary = "Resend mobile OTP",
        description = "Resends an OTP to the mobile number associated with the supplied email."
    )
    @PostMapping("/resend-mobile-otp")
    public String resendMobileOtp(
            @RequestBody Map<String, String> request) {

        String email = request.get("email");

        return authService.resendMobileOtp(email);
    }

    @Operation(
        summary = "Verify email address",
        description = "Verifies the user's email address using the verification token."
    )
    @GetMapping("/verify-email")
    public ResponseEntity<String> verifyEmail(
            @Parameter(
                description = "Email verification token",
                required = true,
                example = "your-email-verification-token"
            )
            @RequestParam String token) {

        return ResponseEntity.ok(authService.verifyEmail(token));
    }

    @Operation(
        summary = "Resend email verification",
        description = "Sends another email verification link to the user."
    )
    @PostMapping("/resend-email-verification")
    public ResponseEntity<String> resendEmailVerification(
            @Valid @RequestBody ResendEmailVerificationRequest request) {

        return ResponseEntity.ok(
                authService.resendEmailVerification(request));
    }
}
