
package com.mathan.nimbusvault.service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mathan.nimbusvault.dto.request.ChangePasswordRequest;
import com.mathan.nimbusvault.dto.request.CheckEmailRequest;
import com.mathan.nimbusvault.dto.request.ForgotPasswordRequest;
import com.mathan.nimbusvault.dto.request.LoginRequest;
import com.mathan.nimbusvault.dto.request.RefreshTokenRequest;
import com.mathan.nimbusvault.dto.request.RegisterRequest;
import com.mathan.nimbusvault.dto.request.ResendEmailVerificationRequest;
import com.mathan.nimbusvault.dto.request.ResetPasswordRequest;
import com.mathan.nimbusvault.dto.request.VerifyMobileRequest;
import com.mathan.nimbusvault.dto.request.VerifyMobileOtpRequest;
import com.mathan.nimbusvault.dto.request.VerifyPasswordResetOtpRequest;

import com.mathan.nimbusvault.dto.response.AuthResponse;

import com.mathan.nimbusvault.entity.ActivityType;
import com.mathan.nimbusvault.entity.EmailVerificationToken;
import com.mathan.nimbusvault.entity.MobileVerificationOtp;
import com.mathan.nimbusvault.entity.PasswordResetOtp;
import com.mathan.nimbusvault.entity.RefreshToken;
import com.mathan.nimbusvault.entity.User;

import com.mathan.nimbusvault.enums.AuthProvider;
import com.mathan.nimbusvault.enums.Role;

import com.mathan.nimbusvault.exception.InvalidCredentialsException;
import com.mathan.nimbusvault.exception.RateLimitExceededException;
import com.mathan.nimbusvault.exception.ResourceNotFoundException;

import com.mathan.nimbusvault.repository.EmailVerificationTokenRepository;
import com.mathan.nimbusvault.repository.MobileVerificationOtpRepository;
import com.mathan.nimbusvault.repository.PasswordResetOtpRepository;
import com.mathan.nimbusvault.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final PasswordResetOtpRepository passwordResetOtpRepository;
    private final MobileVerificationOtpRepository mobileVerificationOtpRepository;
    private final MailService mailService;
    private final RateLimitService rateLimitService;
    private final EmailVerificationTokenRepository emailVerificationTokenRepository;
    private final ActivityLogService activityLogService;

    private final SecureRandom secureRandom = new SecureRandom();

    @Transactional
    public void register(RegisterRequest request) {

        if (userRepository.existsByEmail(request.getEmail())
                || userRepository.existsByMobileNumber(request.getMobileNumber())) {

            throw new RuntimeException("Email or mobile number already registered");
        }

        String encodedPassword = passwordEncoder.encode(request.getPassword());

        User user = new User();

        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPassword(encodedPassword);
        user.setAuthProvider(AuthProvider.LOCAL);
        user.setRole(Role.USER);
        user.setMobileNumber(request.getMobileNumber());
        user.setMobileVerified(false);

        user = userRepository.save(user);

        String emailToken = UUID.randomUUID().toString();

        EmailVerificationToken emailVerificationToken =
                new EmailVerificationToken();

        emailVerificationToken.setToken(emailToken);
        emailVerificationToken.setUser(user);
        emailVerificationToken.setExpiryDate(
                LocalDateTime.now().plusMinutes(15));

        emailVerificationTokenRepository.save(emailVerificationToken);

        mailService.sendEmailVerification(user.getEmail(), emailToken);

        String otp = String.format(
                "%06d",
                secureRandom.nextInt(1_000_000));

        MobileVerificationOtp mobileOtp = new MobileVerificationOtp();

        mobileOtp.setOtp(otp);
        mobileOtp.setUser(user);
        mobileOtp.setExpiryDate(
                LocalDateTime.now().plusMinutes(5));

        mobileVerificationOtpRepository.save(mobileOtp);

        System.out.println("Mobile Verification OTP: " + otp);
    }

    // Login with activity logging
    @Transactional
    public AuthResponse login(LoginRequest request) {

        if (!rateLimitService.allowLoginAttempt()) {
            throw new RateLimitExceededException(
                    "Too many login attempts. Please try again later.");
        }

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() ->
                        new InvalidCredentialsException(
                                "Invalid email or password"));

        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new RuntimeException("Account is disabled");
        }

        if (!Boolean.TRUE.equals(user.getEmailVerified())) {
            throw new RuntimeException(
                    "Please verify your email before logging in");
        }

        if (!passwordEncoder.matches(
                request.getPassword(), user.getPassword())) {

            throw new InvalidCredentialsException(
                    "Invalid email or password");
        }

        String accessToken =
                jwtService.generateToken(user.getEmail());

        RefreshToken refreshToken =
                refreshTokenService.createRefreshToken(user);

        // Record successful login activity
        activityLogService.logActivity(
                user,
                ActivityType.LOGIN,
                "User logged in successfully");

        return new AuthResponse(
                accessToken,
                refreshToken.getToken(),
                "Bearer");
    }

    @Transactional
    public AuthResponse refreshAccessToken(RefreshTokenRequest request) {

        RefreshToken oldToken =
                refreshTokenService.verifyRefreshToken(
                        request.getRefreshToken());

        User user = oldToken.getUser();

        refreshTokenService.revokeRefreshToken(oldToken);

        String accessToken =
                jwtService.generateToken(user.getEmail());

        RefreshToken newRefreshToken =
                refreshTokenService.createRefreshToken(user);

        return new AuthResponse(
                accessToken,
                newRefreshToken.getToken(),
                "Bearer");
    }

    @Transactional
    public void logout(RefreshTokenRequest request, String email) {

        RefreshToken refreshToken =
                refreshTokenService.verifyRefreshToken(
                        request.getRefreshToken());

        if (!refreshToken.getUser().getEmail()
                .equalsIgnoreCase(email)) {

            throw new InvalidCredentialsException(
                    "You cannot revoke another user's token");
        }

        refreshTokenService.revokeRefreshToken(refreshToken);
    }

    @Transactional
    public String forgotPassword(ForgotPasswordRequest request) {

        User user = userRepository
                .findByEmailAndMobileNumber(
                        request.getEmail(),
                        request.getMobileNumber())
                .orElseThrow(() ->
                        new RuntimeException("Invalid email or mobile number"));

        if (!Boolean.TRUE.equals(user.getMobileVerified())) {
            throw new RuntimeException("Mobile number is not verified");
        }

        String otp = String.format(
                "%06d",
                secureRandom.nextInt(1_000_000));

        PasswordResetOtp passwordResetOtp = new PasswordResetOtp();

        passwordResetOtp.setOtp(otp);
        passwordResetOtp.setUser(user);
        passwordResetOtp.setExpiryDate(
                LocalDateTime.now().plusMinutes(5));

        passwordResetOtpRepository.save(passwordResetOtp);

        System.out.println("Password reset OTP: " + otp);

        return "OTP generated successfully";
    }

    @Transactional(readOnly = true)
    public String checkEmail(CheckEmailRequest request) {

        userRepository.findByEmail(request.getEmail())
                .orElseThrow(() ->
                        new RuntimeException("Email not registered"));

        return "Email verified. Please enter your mobile number.";
    }

    @Transactional
    public String verifyMobileAndGenerateOtp(VerifyMobileRequest request) {

        if (!rateLimitService.allowForgotPasswordAttempt()) {
            throw new RateLimitExceededException(
                    "Too many password reset attempts. Please try again later.");
        }

        User user = userRepository
                .findByEmailAndMobileNumber(
                        request.getEmail(),
                        request.getMobileNumber())
                .orElseThrow(() ->
                        new RuntimeException("Invalid email or mobile number"));

        if (!Boolean.TRUE.equals(user.getMobileVerified())) {
            throw new RuntimeException("Mobile number is not verified");
        }

        String otp = String.format(
                "%06d",
                secureRandom.nextInt(1_000_000));

        PasswordResetOtp passwordResetOtp = new PasswordResetOtp();

        passwordResetOtp.setOtp(otp);
        passwordResetOtp.setUser(user);
        passwordResetOtp.setExpiryDate(
                LocalDateTime.now().plusMinutes(5));

        passwordResetOtpRepository.save(passwordResetOtp);

        mailService.sendPasswordResetOtp(user.getEmail(), otp);

        return "OTP generated successfully";
    }

    @Transactional
    public String verifyMobileOtp(VerifyMobileOtpRequest request) {

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        MobileVerificationOtp mobileOtp =
                mobileVerificationOtpRepository
                        .findByOtpAndUserId(
                                request.getOtp(),
                                user.getId())
                        .orElseThrow(() ->
                                new RuntimeException("Invalid OTP"));

        if (mobileOtp.isUsed()) {
            throw new RuntimeException("OTP already used");
        }

        if (mobileOtp.getExpiryDate().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("OTP has expired");
        }

        mobileOtp.setUsed(true);
        user.setMobileVerified(true);

        return "Mobile number verified successfully";
    }

    @Transactional
    public String verifyPasswordResetOtp(
            VerifyPasswordResetOtpRequest request) {

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        PasswordResetOtp resetOtp =
                passwordResetOtpRepository
                        .findByOtpAndUserId(
                                request.getOtp(),
                                user.getId())
                        .orElseThrow(() ->
                                new RuntimeException("Invalid OTP"));

        if (resetOtp.isUsed()) {
            throw new RuntimeException("OTP already used");
        }

        if (resetOtp.getExpiryDate().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("OTP has expired");
        }

        resetOtp.setVerified(true);

        return "Password reset OTP verified successfully";
    }

    @Transactional
    public String resetPassword(ResetPasswordRequest request) {

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        PasswordResetOtp resetOtp =
                passwordResetOtpRepository
                        .findFirstByUserIdAndVerifiedTrueAndUsedFalseOrderByCreatedAtDesc(
                                user.getId())
                        .orElseThrow(() ->
                                new RuntimeException("Please verify OTP first"));

        if (resetOtp.getExpiryDate().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("OTP has expired");
        }

        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new RuntimeException("Passwords do not match");
        }

        String encodedPassword =
                passwordEncoder.encode(request.getNewPassword());

        user.setPassword(encodedPassword);
        resetOtp.setUsed(true);

        return "Password reset successfully";
    }

    @Transactional
    public String changePassword(
            ChangePasswordRequest request,
            String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        if (!passwordEncoder.matches(
                request.getCurrentPassword(),
                user.getPassword())) {

            throw new RuntimeException("Current password is incorrect");
        }

        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new RuntimeException("New passwords do not match");
        }

        if (passwordEncoder.matches(
                request.getNewPassword(),
                user.getPassword())) {

            throw new RuntimeException(
                    "New password must be different from current password");
        }

        user.setPassword(
                passwordEncoder.encode(request.getNewPassword()));

        userRepository.save(user);

        return "Password changed successfully";
    }

    @Transactional
    public String resendMobileOtp(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        if (Boolean.TRUE.equals(user.getMobileVerified())) {
            throw new RuntimeException("Mobile number is already verified");
        }

        List<MobileVerificationOtp> oldOtps =
                mobileVerificationOtpRepository
                        .findByUserIdAndUsedFalse(user.getId());

        for (MobileVerificationOtp oldOtp : oldOtps) {
            oldOtp.setUsed(true);
        }

        String otp = String.format(
                "%06d",
                secureRandom.nextInt(1_000_000));

        MobileVerificationOtp mobileOtp = new MobileVerificationOtp();

        mobileOtp.setOtp(otp);
        mobileOtp.setUser(user);
        mobileOtp.setExpiryDate(LocalDateTime.now().plusMinutes(5));

        mobileVerificationOtpRepository.save(mobileOtp);

        System.out.println("Mobile Verification OTP: " + otp);

        return "New mobile verification OTP generated successfully";
    }

    @Transactional
    public String verifyEmail(String token) {

        EmailVerificationToken verificationToken =
                emailVerificationTokenRepository.findByToken(token)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Invalid email verification link"));

        if (verificationToken.isUsed()) {
            throw new RuntimeException(
                    "Email verification link has already been used");
        }

        if (verificationToken.getExpiryDate().isBefore(LocalDateTime.now())) {
            throw new RuntimeException(
                    "Email verification link has expired");
        }

        User user = verificationToken.getUser();
        user.setEmailVerified(true);

        verificationToken.setUsed(true);

        return "Email verified successfully";
    }

    @Transactional
    public String resendEmailVerification(
            ResendEmailVerificationRequest request) {

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        if (Boolean.TRUE.equals(user.getEmailVerified())) {
            throw new RuntimeException("Email is already verified");
        }

        String emailToken = UUID.randomUUID().toString();

        EmailVerificationToken verificationToken =
                new EmailVerificationToken();

        verificationToken.setToken(emailToken);
        verificationToken.setUser(user);
        verificationToken.setExpiryDate(
                LocalDateTime.now().plusMinutes(15));

        emailVerificationTokenRepository.save(verificationToken);

        mailService.sendEmailVerification(user.getEmail(), emailToken);

        return "New email verification link sent successfully";
    }
}
