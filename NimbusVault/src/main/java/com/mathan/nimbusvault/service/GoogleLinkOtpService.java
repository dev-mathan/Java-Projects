
package com.mathan.nimbusvault.service;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.mathan.nimbusvault.entity.GoogleLinkOtp;
import com.mathan.nimbusvault.entity.User;
import com.mathan.nimbusvault.entity.UserAuthProvider;
import com.mathan.nimbusvault.enums.AuthProvider;
import com.mathan.nimbusvault.repository.GoogleLinkOtpRepository;
import com.mathan.nimbusvault.repository.UserAuthProviderRepository;
import com.mathan.nimbusvault.repository.UserRepository;

@Service
public class GoogleLinkOtpService {

    private static final int MAX_ATTEMPTS = 5;
    private static final int OTP_EXPIRY_MINUTES = 5;

    private final GoogleTokenService googleTokenService;
    private final GoogleLinkOtpRepository googleLinkOtpRepository;
    private final UserRepository userRepository;
    private final UserAuthProviderRepository userAuthProviderRepository;
    private final MailService mailService;
    private final PasswordEncoder passwordEncoder;

    private final SecureRandom secureRandom = new SecureRandom();

    public GoogleLinkOtpService(
            GoogleTokenService googleTokenService,
            GoogleLinkOtpRepository googleLinkOtpRepository,
            UserRepository userRepository,
            UserAuthProviderRepository userAuthProviderRepository,
            MailService mailService,
            PasswordEncoder passwordEncoder) {

        this.googleTokenService = googleTokenService;
        this.googleLinkOtpRepository = googleLinkOtpRepository;
        this.userRepository = userRepository;
        this.userAuthProviderRepository = userAuthProviderRepository;
        this.mailService = mailService;
        this.passwordEncoder = passwordEncoder;
    }

    // Request Google linking OTP
    @Transactional
    public String sendGoogleLinkOtp(String idToken)
            throws GeneralSecurityException, IOException {

        // 1. Verify Google ID token
        GoogleIdToken.Payload payload =
                googleTokenService.verify(idToken);

        String googleId = payload.getSubject();

        // 2. Validate Google identity
        validateGoogleIdentity(payload, googleId);

        // 3. Get authenticated user
        User authenticatedUser = getAuthenticatedUser();

        // 4. Lock the user row to serialize OTP requests
        User user = userRepository.findByIdForUpdate(
                authenticatedUser.getId()
        ).orElseThrow(() -> new IllegalArgumentException(
                "Authenticated user not found"));

        // 5. Validate local account
        validateLocalUser(user);

        // 6. Check whether Google account is already linked
        Optional<UserAuthProvider> existing =
                userAuthProviderRepository.findByProviderAndProviderId(
                        AuthProvider.GOOGLE, googleId);

        if (existing.isPresent()) {
            throw new IllegalArgumentException(
                    "This Google account is already linked");
        }

        // 7. Invalidate all previous unused OTPs
        List<GoogleLinkOtp> previousOtps =
                googleLinkOtpRepository.findByUser_IdAndGoogleIdAndUsedFalse(
                        user.getId(), googleId);

        for (GoogleLinkOtp previousOtp : previousOtps) {
            previousOtp.setUsed(true);
        }

        googleLinkOtpRepository.saveAll(previousOtps);

        // 8. Generate six-digit OTP
        String otp = String.format(
                "%06d",
                secureRandom.nextInt(1_000_000));

        // 9. Store BCrypt hash, never plaintext OTP
        GoogleLinkOtp googleLinkOtp = new GoogleLinkOtp();

        googleLinkOtp.setUser(user);
        googleLinkOtp.setGoogleId(googleId);
        googleLinkOtp.setOtp(passwordEncoder.encode(otp));
        googleLinkOtp.setExpiryDate(
                LocalDateTime.now().plusMinutes(OTP_EXPIRY_MINUTES));
        googleLinkOtp.setUsed(false);
        googleLinkOtp.setAttempts(0);

        googleLinkOtpRepository.save(googleLinkOtp);

        // 10. Send original OTP to local account email
        mailService.sendGoogleLinkOtp(user.getEmail(), otp);

        return "Google account linking OTP sent successfully";
    }

    // Verify Google linking OTP
    @Transactional(noRollbackFor = OtpVerificationException.class)
    public String verifyGoogleLinkOtp(String idToken, String otp)
            throws GeneralSecurityException, IOException {

        // 1. Verify Google ID token
        GoogleIdToken.Payload payload =
                googleTokenService.verify(idToken);

        String googleId = payload.getSubject();

        // 2. Validate Google identity
        validateGoogleIdentity(payload, googleId);

        // 3. Get authenticated user
        User authenticatedUser = getAuthenticatedUser();

        // 4. Lock user row using the same lock order as OTP generation
        User user = userRepository.findByIdForUpdate(
                authenticatedUser.getId()
        ).orElseThrow(() -> new IllegalArgumentException(
                "Authenticated user not found"));

        // 5. Validate local account
        validateLocalUser(user);

        // 6. Check whether Google account is already linked
        Optional<UserAuthProvider> existing =
                userAuthProviderRepository.findByProviderAndProviderId(
                        AuthProvider.GOOGLE, googleId);

        if (existing.isPresent()) {
            throw new IllegalArgumentException(
                    "This Google account is already linked");
        }

        // 7. Lock unused OTP records
        List<GoogleLinkOtp> unusedOtps =
                googleLinkOtpRepository.findUnusedOtpsForUpdate(
                        user.getId(), googleId);

        if (unusedOtps.isEmpty()) {
            throw new OtpVerificationException(
                    "No active OTP found. Please request a new OTP");
        }

        // 8. Only the newest OTP is valid
        GoogleLinkOtp linkOtp = unusedOtps.get(0);

        // Invalidate any unexpected older unused records
        for (int i = 1; i < unusedOtps.size(); i++) {
            unusedOtps.get(i).setUsed(true);
        }

        // 9. Check maximum attempts
        if (linkOtp.getAttempts() >= MAX_ATTEMPTS) {
            linkOtp.setUsed(true);
            googleLinkOtpRepository.saveAll(unusedOtps);

            throw new OtpVerificationException(
                    "Maximum OTP attempts exceeded. Please request a new OTP");
        }

        // 10. Check expiry
        if (linkOtp.getExpiryDate() == null
                || !linkOtp.getExpiryDate().isAfter(LocalDateTime.now())) {

            linkOtp.setUsed(true);
            googleLinkOtpRepository.saveAll(unusedOtps);

            throw new OtpVerificationException(
                    "OTP has expired. Please request a new OTP");
        }

        // 11. Validate six-digit OTP format
        if (otp == null || !otp.matches("\\d{6}")) {

            recordFailedAttempt(unusedOtps, linkOtp);

            throw new OtpVerificationException(
                    "Invalid OTP. Please enter a valid six-digit OTP");
        }

        // 12. Compare submitted OTP with BCrypt hash
        if (!passwordEncoder.matches(otp, linkOtp.getOtp())) {

            recordFailedAttempt(unusedOtps, linkOtp);

            if (linkOtp.getAttempts() >= MAX_ATTEMPTS) {
                throw new OtpVerificationException(
                        "Maximum OTP attempts exceeded. Please request a new OTP");
            }

            throw new OtpVerificationException("Invalid OTP");
        }

        // 13. Link Google account
        UserAuthProvider provider = new UserAuthProvider();

        provider.setUser(user);
        provider.setProvider(AuthProvider.GOOGLE);
        provider.setProviderId(googleId);

        userAuthProviderRepository.save(provider);

        // 14. Mark OTP as used
        linkOtp.setUsed(true);
        googleLinkOtpRepository.saveAll(unusedOtps);

        return "Google account linked successfully";
    }

    // Record incorrect OTP attempt
    private void recordFailedAttempt(
            List<GoogleLinkOtp> unusedOtps,
            GoogleLinkOtp linkOtp) {

        linkOtp.setAttempts(linkOtp.getAttempts() + 1);

        if (linkOtp.getAttempts() >= MAX_ATTEMPTS) {
            linkOtp.setUsed(true);
        }

        googleLinkOtpRepository.saveAll(unusedOtps);
    }

    // Validate Google identity
    private void validateGoogleIdentity(
            GoogleIdToken.Payload payload,
            String googleId) {

        if (googleId == null || googleId.isBlank()) {
            throw new IllegalArgumentException(
                    "Invalid Google account identity");
        }

        if (!Boolean.TRUE.equals(payload.getEmailVerified())) {
            throw new IllegalArgumentException(
                    "Google email is not verified");
        }

        if (payload.getEmail() == null
                || payload.getEmail().isBlank()) {
            throw new IllegalArgumentException(
                    "Google email is missing");
        }
    }

    // Validate NimbusVault local account
    private void validateLocalUser(User user) {

        if (user.getAuthProvider() != AuthProvider.LOCAL) {
            throw new IllegalArgumentException(
                    "Only LOCAL accounts can link a Google account");
        }

        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new IllegalArgumentException("Account is disabled");
        }

        if (!Boolean.TRUE.equals(user.getEmailVerified())) {
            throw new IllegalArgumentException(
                    "Please verify your NimbusVault email first");
        }
    }

    // Get authenticated NimbusVault user
    private User getAuthenticatedUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {

            throw new IllegalArgumentException(
                    "Please login to your NimbusVault account first");
        }

        String email = authentication.getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Authenticated user not found"));
    }

    // Custom exception to commit failed-attempt updates
    private static class OtpVerificationException
            extends IllegalArgumentException {

        private static final long serialVersionUID = 1L;

        public OtpVerificationException(String message) {
            super(message);
        }
    }
}
