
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
import com.mathan.nimbusvault.dto.request.SendPasswordResetOtpRequest;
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
import com.mathan.nimbusvault.repository.RefreshTokenRepository;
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

    private final RefreshTokenRepository refreshTokenRepository;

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

            throw new IllegalArgumentException(
                    "Email or mobile number already registered");
        }

        User user = new User();

        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setAuthProvider(AuthProvider.LOCAL);
        user.setRole(Role.USER);
        user.setMobileNumber(request.getMobileNumber());

        // Registration does not require email verification.
        user.setEmailVerified(true);
        user.setMobileVerified(false);

        userRepository.save(user);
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

        // Check whether the account is enabled.
        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new InvalidCredentialsException(
                    "Invalid email or password");
        }

        // Email verification is not required for login.
        // Validate the user's password.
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
                "Bearer",
                user.getRole().name()
        );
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

        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new InvalidCredentialsException(
                    "Account is disabled");
        }

        refreshTokenService.revokeRefreshToken(oldToken);

        String accessToken =
                jwtService.generateToken(user.getEmail());

        RefreshToken newRefreshToken =
                refreshTokenService.createRefreshToken(user);

        return new AuthResponse(
                accessToken,
                newRefreshToken.getToken(),
                "Bearer",
                user.getRole().name()
        );
    }

 // =========================================================
 // LOGOUT
 // =========================================================

 @Transactional
 public void logout(RefreshTokenRequest request, String email) {

     RefreshToken refreshToken =
             refreshTokenService.verifyRefreshToken(
                     request.getRefreshToken());

     User user = refreshToken.getUser();

     if (!user.getEmail().equalsIgnoreCase(email)) {

         throw new InvalidCredentialsException(
                 "You cannot revoke another user's token");
     }

     // Record logout activity.
     activityLogService.logActivity(
             user,
             ActivityType.LOGOUT,
             "User logged out successfully");

     // Revoke the refresh token.
     refreshTokenService.revokeRefreshToken(refreshToken);
 }
    // =========================================================
    // CHECK EMAIL AND SEND PASSWORD RESET LINK
    // =========================================================

    @Transactional
    public String checkEmail(CheckEmailRequest request) {

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Email not registered"));

        List<PasswordResetOtp> oldOtps =
                passwordResetOtpRepository
                        .findByUserIdAndUsedFalse(user.getId());

        for (PasswordResetOtp oldOtp : oldOtps) {
            oldOtp.setUsed(true);
        }

        List<PasswordResetToken> oldTokens =
                passwordResetTokenRepository
                        .findByUserIdAndUsedFalse(user.getId());

        for (PasswordResetToken oldToken : oldTokens) {
            oldToken.setUsed(true);
        }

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
                                new ResourceNotFoundException(
                                        "Invalid password reset link"));

        if (resetToken.isUsed()) {
            throw new IllegalStateException(
                    "Password reset link has already been used");
        }

        if (resetToken.getExpiryDate()
                .isBefore(LocalDateTime.now())) {

            throw new IllegalStateException(
                    "Password reset link has expired");
        }

        resetToken.setVerified(true);

        return "Email reset link verified successfully. You can now request an email OTP.";
    }

    // =========================================================
    // SEND PASSWORD RESET OTP TO EMAIL
    // =========================================================

    @Transactional
    public String sendPasswordResetOtp(
            SendPasswordResetOtpRequest request) {

        if (!rateLimitService.allowForgotPasswordAttempt()) {
            throw new RateLimitExceededException(
                    "Too many password reset attempts. Please try again later.");
        }

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Email not registered"));

        PasswordResetToken resetToken =
                passwordResetTokenRepository
                        .findFirstByUserIdAndVerifiedTrueAndUsedFalseOrderByCreatedAtDesc(
                                user.getId())
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Please verify your email reset link first"));

        if (resetToken.getExpiryDate()
                .isBefore(LocalDateTime.now())) {

            throw new IllegalStateException(
                    "Password reset email link has expired");
        }

        invalidateUnusedPasswordResetOtps(user.getId());

        String otp = generateOtp();

        PasswordResetOtp resetOtp =
                new PasswordResetOtp();

        resetOtp.setOtp(otp);
        resetOtp.setUser(user);
        resetOtp.setExpiryDate(
                LocalDateTime.now().plusMinutes(5));
        resetOtp.setVerified(false);
        resetOtp.setUsed(false);

        passwordResetOtpRepository.save(resetOtp);

        mailService.sendPasswordResetOtp(
                user.getEmail(),
                otp);

        return "Password reset OTP sent to your registered email. It expires in 5 minutes.";
    }

    // =========================================================
    // RESEND PASSWORD RESET EMAIL OTP
    // =========================================================

    @Transactional
    public String resendPasswordResetOtp(
            SendPasswordResetOtpRequest request) {

        if (!rateLimitService.allowForgotPasswordAttempt()) {
            throw new RateLimitExceededException(
                    "Too many password reset attempts. Please try again later.");
        }

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Email not registered"));

        PasswordResetToken resetToken =
                passwordResetTokenRepository
                        .findFirstByUserIdAndVerifiedTrueAndUsedFalseOrderByCreatedAtDesc(
                                user.getId())
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Please verify your email reset link first"));

        if (resetToken.getExpiryDate()
                .isBefore(LocalDateTime.now())) {

            throw new IllegalStateException(
                    "Password reset email link has expired");
        }

        invalidateUnusedPasswordResetOtps(user.getId());

        String otp = generateOtp();

        PasswordResetOtp resetOtp =
                new PasswordResetOtp();

        resetOtp.setOtp(otp);
        resetOtp.setUser(user);
        resetOtp.setExpiryDate(
                LocalDateTime.now().plusMinutes(5));
        resetOtp.setVerified(false);
        resetOtp.setUsed(false);

        passwordResetOtpRepository.save(resetOtp);

        mailService.sendPasswordResetOtp(
                user.getEmail(),
                otp);

        return "A new password reset OTP has been sent to your registered email.";
    }

    // =========================================================
    // VERIFY REGISTRATION MOBILE OTP
    // =========================================================

    @Transactional
    public String verifyMobileOtp(VerifyMobileOtpRequest request) {

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        if (Boolean.TRUE.equals(user.getMobileVerified())) {
            throw new IllegalStateException(
                    "Mobile number is already verified");
        }

        MobileVerificationOtp mobileOtp =
                mobileVerificationOtpRepository
                        .findByOtpAndUserId(
                                request.getOtp(),
                                user.getId())
                        .orElseThrow(() ->
                                new InvalidCredentialsException("Invalid OTP"));

        if (mobileOtp.isUsed()) {
            throw new IllegalStateException("OTP already used");
        }

        if (mobileOtp.getExpiryDate()
                .isBefore(LocalDateTime.now())) {

            throw new IllegalStateException("OTP has expired");
        }

        mobileOtp.setUsed(true);
        user.setMobileVerified(true);

        return "Mobile number verified successfully";
    }

    // =========================================================
    // VERIFY PASSWORD RESET EMAIL OTP
    // =========================================================

    @Transactional
    public String verifyPasswordResetOtp(
            VerifyPasswordResetOtpRequest request) {

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        PasswordResetToken resetToken =
                passwordResetTokenRepository
                        .findFirstByUserIdAndVerifiedTrueAndUsedFalseOrderByCreatedAtDesc(
                                user.getId())
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Please verify your email reset link first"));

        if (resetToken.getExpiryDate()
                .isBefore(LocalDateTime.now())) {

            throw new IllegalStateException(
                    "Password reset email link has expired");
        }

        PasswordResetOtp resetOtp =
                passwordResetOtpRepository
                        .findByOtpAndUserId(
                                request.getOtp(),
                                user.getId())
                        .orElseThrow(() ->
                                new InvalidCredentialsException(
                                        "Invalid password reset OTP"));

        if (resetOtp.isUsed()) {
            throw new IllegalStateException("OTP already used");
        }

        if (resetOtp.getExpiryDate()
                .isBefore(LocalDateTime.now())) {

            throw new IllegalStateException("OTP has expired");
        }

        resetOtp.setVerified(true);

        return "Password reset email OTP verified successfully.";
    }

    // =========================================================
    // RESET PASSWORD
    // =========================================================

    @Transactional
    public String resetPassword(ResetPasswordRequest request) {

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        PasswordResetToken resetToken =
                passwordResetTokenRepository
                        .findFirstByUserIdAndVerifiedTrueAndUsedFalseOrderByCreatedAtDesc(
                                user.getId())
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Please verify your password reset email link first"));

        PasswordResetOtp resetOtp =
                passwordResetOtpRepository
                        .findFirstByUserIdAndVerifiedTrueAndUsedFalseOrderByCreatedAtDesc(
                                user.getId())
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Please verify your email OTP first"));

        LocalDateTime now = LocalDateTime.now();

        if (resetToken.getExpiryDate().isBefore(now)) {
            throw new IllegalStateException(
                    "Password reset email link has expired");
        }

        if (resetOtp.getExpiryDate().isBefore(now)) {
            throw new IllegalStateException(
                    "Password reset email OTP has expired");
        }

        if (!request.getNewPassword()
                .equals(request.getConfirmPassword())) {

            throw new IllegalArgumentException(
                    "Passwords do not match");
        }

        user.setPassword(
                passwordEncoder.encode(request.getNewPassword()));

        resetToken.setUsed(true);
        resetOtp.setUsed(true);

        // Invalidate every active session after password reset.
        revokeAllActiveRefreshTokens(user.getId());

        mailService.sendPasswordResetSuccess(user.getEmail());

        return "Password reset successfully. A confirmation email has been sent.";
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
                        new ResourceNotFoundException("User not found"));

        if (!passwordEncoder.matches(
                request.getCurrentPassword(),
                user.getPassword())) {

            throw new InvalidCredentialsException(
                    "Current password is incorrect");
        }

        if (!request.getNewPassword()
                .equals(request.getConfirmPassword())) {

            throw new IllegalArgumentException(
                    "New passwords do not match");
        }

        if (passwordEncoder.matches(
                request.getNewPassword(),
                user.getPassword())) {

            throw new IllegalArgumentException(
                    "New password must be different from current password");
        }

        user.setPassword(
                passwordEncoder.encode(request.getNewPassword()));

        // Invalidate every active session after password change.
        revokeAllActiveRefreshTokens(user.getId());

        return "Password changed successfully. Please log in again.";
    }

    // =========================================================
    // RESEND MOBILE VERIFICATION OTP
    // =========================================================

    @Transactional
    public String resendMobileOtp(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        if (Boolean.TRUE.equals(user.getMobileVerified())) {
            throw new IllegalStateException(
                    "Mobile number is already verified");
        }

        List<MobileVerificationOtp> oldOtps =
                mobileVerificationOtpRepository
                        .findByUserIdAndUsedFalse(user.getId());

        for (MobileVerificationOtp oldOtp : oldOtps) {
            oldOtp.setUsed(true);
        }

        String otp = generateOtp();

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
                                new ResourceNotFoundException(
                                        "Invalid email verification link"));

        if (verificationToken.isUsed()) {
            throw new IllegalStateException(
                    "Email verification link has already been used");
        }

        if (verificationToken.getExpiryDate()
                .isBefore(LocalDateTime.now())) {

            throw new IllegalStateException(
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
                        new ResourceNotFoundException("User not found"));

        if (Boolean.TRUE.equals(user.getEmailVerified())) {
            throw new IllegalStateException(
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

    // =========================================================
    // REVOKE ALL ACTIVE REFRESH TOKENS
    // =========================================================

    private void revokeAllActiveRefreshTokens(UUID userId) {

        List<RefreshToken> activeTokens =
                refreshTokenRepository
                        .findByUser_IdAndRevokedFalse(userId);

        for (RefreshToken token : activeTokens) {
            token.setRevoked(true);
        }

        refreshTokenRepository.saveAll(activeTokens);
    }

    // =========================================================
    // PRIVATE HELPER METHODS
    // =========================================================

    private String generateOtp() {

        return String.format(
                "%06d",
                secureRandom.nextInt(1_000_000));
    }

    private void invalidateUnusedPasswordResetOtps(UUID userId) {

        List<PasswordResetOtp> oldOtps =
                passwordResetOtpRepository
                        .findByUserIdAndUsedFalse(userId);

        for (PasswordResetOtp oldOtp : oldOtps) {
            oldOtp.setUsed(true);
        }
    }
}
