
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
import com.mathan.nimbusvault.entity.PasswordResetToken;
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
import com.mathan.nimbusvault.repository.PasswordResetTokenRepository;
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
    private final PasswordResetTokenRepository passwordResetTokenRepository;

    private final MobileVerificationOtpRepository mobileVerificationOtpRepository;
    private final EmailVerificationTokenRepository emailVerificationTokenRepository;

    private final MailService mailService;
    private final SmsService smsService;
    private final RateLimitService rateLimitService;
    private final ActivityLogService activityLogService;

    private final SecureRandom secureRandom = new SecureRandom();

    // =========================================================
    // REGISTER
    // =========================================================

    @Transactional
    public void register(RegisterRequest request) {

        if (userRepository.existsByEmail(request.getEmail())
                || userRepository.existsByMobileNumber(request.getMobileNumber())) {

            throw new RuntimeException(
                    "Email or mobile number already registered");
        }

        User user = new User();

        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setAuthProvider(AuthProvider.LOCAL);
        user.setRole(Role.USER);
        user.setMobileNumber(request.getMobileNumber());

        // Mobile verification is optional during registration.
        user.setMobileVerified(false);

        user = userRepository.save(user);

        String emailToken = UUID.randomUUID().toString();

        EmailVerificationToken verificationToken =
                new EmailVerificationToken();

        verificationToken.setToken(emailToken);
        verificationToken.setUser(user);
        verificationToken.setExpiryDate(
                LocalDateTime.now().plusMinutes(15));

        emailVerificationTokenRepository.save(verificationToken);

        mailService.sendEmailVerification(
                user.getEmail(),
                emailToken);
    }

    // =========================================================
    // LOGIN
    // =========================================================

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

        // Email verification is mandatory.
        if (!Boolean.TRUE.equals(user.getEmailVerified())) {
            throw new RuntimeException(
                    "Please verify your email before logging in");
        }

        // Mobile verification is not required for login.

        if (!passwordEncoder.matches(
                request.getPassword(),
                user.getPassword())) {

            throw new InvalidCredentialsException(
                    "Invalid email or password");
        }

        String accessToken =
                jwtService.generateToken(user.getEmail());

        RefreshToken refreshToken =
                refreshTokenService.createRefreshToken(user);

        activityLogService.logActivity(
                user,
                ActivityType.LOGIN,
                "User logged in successfully");

        return new AuthResponse(
                accessToken,
                refreshToken.getToken(),
                "Bearer");
    }

    // =========================================================
    // REFRESH ACCESS TOKEN
    // =========================================================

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

    // =========================================================
    // LOGOUT
    // =========================================================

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

    // =========================================================
    // CHECK EMAIL AND SEND PASSWORD RESET LINK
    // =========================================================

    @Transactional
    public String checkEmail(CheckEmailRequest request) {

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() ->
                        new RuntimeException("Email not registered"));

        // Invalidate previous unused password-reset OTPs.
        List<PasswordResetOtp> oldOtps =
                passwordResetOtpRepository
                        .findByUserIdAndUsedFalse(user.getId());

        for (PasswordResetOtp oldOtp : oldOtps) {
            oldOtp.setUsed(true);
        }

        // Invalidate previous unused password-reset tokens.
        List<PasswordResetToken> oldTokens =
                passwordResetTokenRepository
                        .findByUserIdAndUsedFalse(user.getId());

        for (PasswordResetToken oldToken : oldTokens) {
            oldToken.setUsed(true);
        }

        // Generate a new email reset token.
        String token = UUID.randomUUID().toString();

        PasswordResetToken resetToken =
                new PasswordResetToken();

        resetToken.setToken(token);
        resetToken.setUser(user);
        resetToken.setExpiryDate(
                LocalDateTime.now().plusMinutes(15));
        resetToken.setVerified(false);
        resetToken.setUsed(false);

        passwordResetTokenRepository.save(resetToken);

        // Send only the email link at this stage.
        // SMS OTP is generated after email-link verification.
        mailService.sendPasswordResetLink(
                user.getEmail(),
                token);

        return "Password reset link sent to your registered email.";
    }

    // =========================================================
    // VERIFY PASSWORD RESET EMAIL LINK
    // =========================================================

    @Transactional
    public String verifyPasswordResetLink(String token) {

        PasswordResetToken resetToken =
                passwordResetTokenRepository.findByToken(token)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Invalid password reset link"));

        if (resetToken.isUsed()) {
            throw new RuntimeException(
                    "Password reset link has already been used");
        }

        if (resetToken.getExpiryDate()
                .isBefore(LocalDateTime.now())) {

            throw new RuntimeException(
                    "Password reset link has expired");
        }

        resetToken.setVerified(true);

        return "Email reset link verified successfully. Please enter your registered mobile number.";
    }

    // =========================================================
    // VERIFY REGISTERED MOBILE AND GENERATE PASSWORD RESET OTP
    // =========================================================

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
                        new RuntimeException(
                                "Invalid email or mobile number"));

        // Require a verified, valid email reset link.
        PasswordResetToken resetToken =
                passwordResetTokenRepository
                        .findFirstByUserIdAndVerifiedTrueAndUsedFalseOrderByCreatedAtDesc(
                                user.getId())
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Please verify your email reset link first"));

        if (resetToken.getExpiryDate()
                .isBefore(LocalDateTime.now())) {

            throw new RuntimeException(
                    "Password reset email link has expired");
        }

        // Mobile verification is not required.
        // Matching the registered mobile number is sufficient.

        // Invalidate previous unused password-reset OTPs.
        List<PasswordResetOtp> oldOtps =
                passwordResetOtpRepository
                        .findByUserIdAndUsedFalse(user.getId());

        for (PasswordResetOtp oldOtp : oldOtps) {
            oldOtp.setUsed(true);
        }

        // Generate a six-digit OTP.
        String otp = String.format(
                "%06d",
                secureRandom.nextInt(1_000_000));

        PasswordResetOtp resetOtp =
                new PasswordResetOtp();

        resetOtp.setOtp(otp);
        resetOtp.setUser(user);
        resetOtp.setExpiryDate(
                LocalDateTime.now().plusMinutes(5));
        resetOtp.setVerified(false);
        resetOtp.setUsed(false);

        passwordResetOtpRepository.save(resetOtp);

        // Send OTP to the registered mobile number.
        smsService.sendOtp(
                user.getMobileNumber(),
                otp);

        return "OTP sent to your registered mobile number. It expires in 5 minutes.";
    }

    // =========================================================
    // RESEND PASSWORD RESET OTP
    // =========================================================

    @Transactional
    public String resendPasswordResetOtp(VerifyMobileRequest request) {

        if (!rateLimitService.allowForgotPasswordAttempt()) {
            throw new RateLimitExceededException(
                    "Too many password reset attempts. Please try again later.");
        }

        User user = userRepository
                .findByEmailAndMobileNumber(
                        request.getEmail(),
                        request.getMobileNumber())
                .orElseThrow(() ->
                        new RuntimeException(
                                "Invalid email or mobile number"));

        // Email link must already be verified.
        PasswordResetToken resetToken =
                passwordResetTokenRepository
                        .findFirstByUserIdAndVerifiedTrueAndUsedFalseOrderByCreatedAtDesc(
                                user.getId())
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Please verify your email reset link first"));

        if (resetToken.getExpiryDate()
                .isBefore(LocalDateTime.now())) {

            throw new RuntimeException(
                    "Password reset email link has expired. Please request a new link.");
        }

        // Invalidate all previous unused OTPs.
        List<PasswordResetOtp> oldOtps =
                passwordResetOtpRepository
                        .findByUserIdAndUsedFalse(user.getId());

        for (PasswordResetOtp oldOtp : oldOtps) {
            oldOtp.setUsed(true);
        }

        // Generate a new OTP.
        String otp = String.format(
                "%06d",
                secureRandom.nextInt(1_000_000));

        PasswordResetOtp newOtp =
                new PasswordResetOtp();

        newOtp.setOtp(otp);
        newOtp.setUser(user);
        newOtp.setExpiryDate(
                LocalDateTime.now().plusMinutes(5));
        newOtp.setVerified(false);
        newOtp.setUsed(false);

        passwordResetOtpRepository.save(newOtp);

        smsService.sendOtp(
                user.getMobileNumber(),
                otp);

        return "A new password reset OTP has been sent. The previous OTP is no longer valid.";
    }

    // =========================================================
    // VERIFY OPTIONAL REGISTRATION MOBILE OTP
    // =========================================================

    @Transactional
    public String verifyMobileOtp(VerifyMobileOtpRequest request) {

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        if (Boolean.TRUE.equals(user.getMobileVerified())) {
            throw new RuntimeException(
                    "Mobile number is already verified");
        }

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

        if (mobileOtp.getExpiryDate()
                .isBefore(LocalDateTime.now())) {

            throw new RuntimeException("OTP has expired");
        }

        mobileOtp.setUsed(true);
        user.setMobileVerified(true);

        return "Mobile number verified successfully";
    }

    // =========================================================
    // VERIFY PASSWORD RESET SMS OTP
    // =========================================================

    @Transactional
    public String verifyPasswordResetOtp(
            VerifyPasswordResetOtpRequest request) {

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        // Email reset link must already be verified.
        PasswordResetToken resetToken =
                passwordResetTokenRepository
                        .findFirstByUserIdAndVerifiedTrueAndUsedFalseOrderByCreatedAtDesc(
                                user.getId())
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Please verify your email reset link first"));

        if (resetToken.getExpiryDate()
                .isBefore(LocalDateTime.now())) {

            throw new RuntimeException(
                    "Password reset email link has expired");
        }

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

        if (resetOtp.getExpiryDate()
                .isBefore(LocalDateTime.now())) {

            throw new RuntimeException("OTP has expired");
        }

        resetOtp.setVerified(true);

        return "Password reset SMS OTP verified successfully.";
    }

    // =========================================================
    // RESET PASSWORD - EMAIL LINK AND SMS OTP REQUIRED
    // =========================================================

    @Transactional
    public String resetPassword(ResetPasswordRequest request) {

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        // Check the latest verified, unused email reset token.
        PasswordResetToken resetToken =
                passwordResetTokenRepository
                        .findFirstByUserIdAndVerifiedTrueAndUsedFalseOrderByCreatedAtDesc(
                                user.getId())
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Please verify your password reset email link first"));

        // Check the latest verified, unused SMS OTP.
        PasswordResetOtp resetOtp =
                passwordResetOtpRepository
                        .findFirstByUserIdAndVerifiedTrueAndUsedFalseOrderByCreatedAtDesc(
                                user.getId())
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Please verify your SMS OTP first"));

        LocalDateTime now = LocalDateTime.now();

        if (resetToken.getExpiryDate().isBefore(now)) {
            throw new RuntimeException(
                    "Password reset email link has expired");
        }

        if (resetOtp.getExpiryDate().isBefore(now)) {
            throw new RuntimeException(
                    "Password reset SMS OTP has expired");
        }

        if (!request.getNewPassword()
                .equals(request.getConfirmPassword())) {

            throw new RuntimeException("Passwords do not match");
        }

        user.setPassword(
                passwordEncoder.encode(request.getNewPassword()));

        // Mark both verification records as used.
        resetToken.setUsed(true);
        resetOtp.setUsed(true);

        return "Password reset successfully";
    }

    // =========================================================
    // CHANGE PASSWORD
    // =========================================================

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

            throw new RuntimeException(
                    "Current password is incorrect");
        }

        if (!request.getNewPassword()
                .equals(request.getConfirmPassword())) {

            throw new RuntimeException(
                    "New passwords do not match");
        }

        if (passwordEncoder.matches(
                request.getNewPassword(),
                user.getPassword())) {

            throw new RuntimeException(
                    "New password must be different from current password");
        }

        user.setPassword(
                passwordEncoder.encode(request.getNewPassword()));

        return "Password changed successfully";
    }

    // =========================================================
    // RESEND MOBILE VERIFICATION OTP (REGISTRATION)
    // =========================================================

    @Transactional
    public String resendMobileOtp(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        if (Boolean.TRUE.equals(user.getMobileVerified())) {
            throw new RuntimeException(
                    "Mobile number is already verified");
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

        MobileVerificationOtp mobileOtp =
                new MobileVerificationOtp();

        mobileOtp.setOtp(otp);
        mobileOtp.setUser(user);
        mobileOtp.setExpiryDate(
                LocalDateTime.now().plusMinutes(5));

        mobileVerificationOtpRepository.save(mobileOtp);

        smsService.sendOtp(
                user.getMobileNumber(),
                otp);

        return "New mobile verification OTP sent successfully";
    }

    // =========================================================
    // VERIFY REGISTRATION EMAIL
    // =========================================================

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

        if (verificationToken.getExpiryDate()
                .isBefore(LocalDateTime.now())) {

            throw new RuntimeException(
                    "Email verification link has expired");
        }

        User user = verificationToken.getUser();

        user.setEmailVerified(true);

        verificationToken.setUsed(true);

        return "Email verified successfully";
    }

    // =========================================================
    // RESEND REGISTRATION EMAIL VERIFICATION
    // =========================================================

    @Transactional
    public String resendEmailVerification(
            ResendEmailVerificationRequest request) {

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        if (Boolean.TRUE.equals(user.getEmailVerified())) {
            throw new RuntimeException(
                    "Email is already verified");
        }

        String emailToken = UUID.randomUUID().toString();

        EmailVerificationToken verificationToken =
                new EmailVerificationToken();

        verificationToken.setToken(emailToken);
        verificationToken.setUser(user);
        verificationToken.setExpiryDate(
                LocalDateTime.now().plusMinutes(15));

        emailVerificationTokenRepository.save(verificationToken);

        mailService.sendEmailVerification(
                user.getEmail(),
                emailToken);

        return "New email verification link sent successfully";
    }
}
