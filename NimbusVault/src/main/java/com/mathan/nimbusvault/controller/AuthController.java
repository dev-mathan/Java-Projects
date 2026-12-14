
package com.mathan.nimbusvault.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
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
import com.mathan.nimbusvault.dto.request.SendPasswordResetOtpRequest;
import com.mathan.nimbusvault.dto.request.VerifyMobileOtpRequest;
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

    // REGISTER
    @Operation(
        summary = "Register a new user",
        description = "Creates a new NimbusVault user account without requiring email or mobile verification."
    )
    @PostMapping("/register")
    public ResponseEntity<Map<String, String>> register(
            @Valid @RequestBody RegisterRequest request) {

        authService.register(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(Map.of(
                        "message",
                        "Account created successfully. Please log in."
                ));
    }

    // LOGIN
    @Operation(
        summary = "User login",
        description = "Authenticates a user and returns access token, refresh token, and role."
    )
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request) {

        AuthResponse response = authService.login(request);

        return ResponseEntity.ok(response);
    }

    // REFRESH TOKEN
    @Operation(
        summary = "Refresh access token",
        description = "Generates a new access token using a valid refresh token."
    )
    @PostMapping("/refresh-token")
    public ResponseEntity<AuthResponse> refreshToken(
            @Valid @RequestBody RefreshTokenRequest request) {

        AuthResponse response =
                authService.refreshAccessToken(request);

        return ResponseEntity.ok(response);
    }

    // LOGOUT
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

    // CHECK EMAIL FOR PASSWORD RECOVERY
    @Operation(
        summary = "Check email for password recovery",
        description = "Checks whether the supplied email belongs to an existing account and sends a password-reset link."
    )
    @PostMapping("/forgot-password/check-email")
    public ResponseEntity<String> checkEmail(
            @Valid @RequestBody CheckEmailRequest request) {

        return ResponseEntity.ok(
                authService.checkEmail(request));
    }

    // VERIFY PASSWORD RESET EMAIL LINK
    @Operation(
        summary = "Verify password reset email link",
        description = "Validates the password-reset token sent to the registered email."
    )
    @GetMapping("/verify-password-reset-link")
    public ResponseEntity<String> verifyPasswordResetLink(
            @Parameter(
                description = "Password reset token",
                required = true,
                example = "your-password-reset-token"
            )
            @RequestParam String token) {

        return ResponseEntity.ok(
                authService.verifyPasswordResetLink(token));
    }

    // SEND PASSWORD RESET OTP TO EMAIL
    @Operation(
        summary = "Send password reset email OTP",
        description = "Sends a six-digit password-reset OTP after the reset link is verified."
    )
    @PostMapping("/forgot-password/send-otp")
    public ResponseEntity<String> sendPasswordResetOtp(
            @Valid @RequestBody SendPasswordResetOtpRequest request) {

        return ResponseEntity.ok(
                authService.sendPasswordResetOtp(request));
    }

    // VERIFY PASSWORD RESET EMAIL OTP
    @Operation(
        summary = "Verify password reset email OTP",
        description = "Validates the OTP sent to the registered email."
    )
    @PostMapping("/forgot-password/verify-otp")
    public ResponseEntity<String> verifyPasswordResetOtp(
            @Valid @RequestBody VerifyPasswordResetOtpRequest request) {

        return ResponseEntity.ok(
                authService.verifyPasswordResetOtp(request));
    }

    // RESEND PASSWORD RESET EMAIL OTP
    @Operation(
        summary = "Resend password reset email OTP",
        description = "Generates a new email OTP and invalidates the previous OTP."
    )
    @PostMapping("/forgot-password/resend-otp")
    public ResponseEntity<String> resendPasswordResetOtp(
            @Valid @RequestBody SendPasswordResetOtpRequest request) {

        return ResponseEntity.ok(
                authService.resendPasswordResetOtp(request));
    }

    // RESET PASSWORD
    @Operation(
        summary = "Reset password",
        description = "Sets a new password after successful email-link and email-OTP verification."
    )
    @PostMapping("/reset-password")
    public ResponseEntity<String> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {

        return ResponseEntity.ok(
                authService.resetPassword(request));
    }

    // CHANGE PASSWORD
    @Operation(
        summary = "Change password",
        description = "Changes the password of the currently authenticated user."
    )
    @PostMapping("/change-password")
    public ResponseEntity<String> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            Authentication authentication) {

        String email = authentication.getName();

        return ResponseEntity.ok(
                authService.changePassword(request, email));
    }

    // VERIFY OPTIONAL REGISTRATION MOBILE OTP
    @Operation(
        summary = "Verify registration mobile OTP",
        description = "Verifies a user's mobile number when optional verification is requested."
    )
    @PostMapping("/verify-mobile-otp")
    public ResponseEntity<String> verifyMobileOtp(
            @Valid @RequestBody VerifyMobileOtpRequest request) {

        return ResponseEntity.ok(
                authService.verifyMobileOtp(request));
    }

    // RESEND REGISTRATION MOBILE OTP
    @Operation(
        summary = "Resend registration mobile OTP",
        description = "Resends an OTP to the mobile number associated with the supplied email."
    )
    @PostMapping("/resend-mobile-otp")
    public ResponseEntity<String> resendMobileOtp(
            @RequestBody Map<String, String> request) {

        String email = request.get("email");

        return ResponseEntity.ok(
                authService.resendMobileOtp(email));
    }

    // VERIFY REGISTRATION EMAIL
    @Operation(
        summary = "Verify email address",
        description = "Verifies the user's registration email using the verification token."
    )
    @GetMapping("/verify-email")
    public ResponseEntity<String> verifyEmail(
            @Parameter(
                description = "Email verification token",
                required = true,
                example = "your-email-verification-token"
            )
            @RequestParam String token) {

        return ResponseEntity.ok(
                authService.verifyEmail(token));
    }

    // RESEND REGISTRATION EMAIL VERIFICATION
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
