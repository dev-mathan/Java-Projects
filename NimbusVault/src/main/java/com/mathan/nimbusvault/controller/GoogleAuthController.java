
package com.mathan.nimbusvault.controller;

import java.io.IOException;
import java.security.GeneralSecurityException;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.mathan.nimbusvault.dto.request.GoogleLoginRequest;
import com.mathan.nimbusvault.dto.request.VerifyGoogleLinkOtpRequest;
import com.mathan.nimbusvault.dto.request.GoogleLinkOtpRequest;
import com.mathan.nimbusvault.dto.response.AuthResponse;
import com.mathan.nimbusvault.service.GoogleAuthService;
import com.mathan.nimbusvault.service.GoogleLinkOtpService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(
    name = "Google Authentication",
    description = "APIs for Google login and secure Google account linking using OTP verification"
)
public class GoogleAuthController {

    private final GoogleAuthService googleAuthService;
    private final GoogleLinkOtpService googleLinkOtpService;

    @Operation(
        summary = "Login with Google",
        description = "Authenticates a user using a valid Google ID token and returns the authentication response with JWT tokens."
    )
    @PostMapping("/google")
    public ResponseEntity<AuthResponse> googleLogin(
            @Valid @RequestBody GoogleLoginRequest request)
            throws GeneralSecurityException, IOException {

        AuthResponse response =
                googleAuthService.googleLogin(request.getIdToken());

        return ResponseEntity.ok(response);
    }

    @Operation(
        summary = "Request Google account-linking OTP",
        description = "Sends an OTP to verify the user's identity before linking a Google account."
    )
    @PostMapping("/google/link/request-otp")
    public ResponseEntity<String> requestGoogleLinkOtp(
            @Valid @RequestBody GoogleLinkOtpRequest request)
            throws GeneralSecurityException, IOException {

        String response = googleLinkOtpService.sendGoogleLinkOtp(
                request.getIdToken());

        return ResponseEntity.ok(response);
    }

    @Operation(
        summary = "Verify Google account-linking OTP",
        description = "Verifies the OTP and completes the Google account-linking process."
    )
    @PostMapping("/google/link/verify-otp")
    public ResponseEntity<String> verifyGoogleLinkOtp(
            @Valid @RequestBody VerifyGoogleLinkOtpRequest request)
            throws GeneralSecurityException, IOException {

        String response = googleLinkOtpService.verifyGoogleLinkOtp(
                request.getIdToken(),
                request.getOtp());

        return ResponseEntity.ok(response);
    }
}
