
package com.mathan.nimbusvault.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.mathan.nimbusvault.dto.request.LoginRequest;
import com.mathan.nimbusvault.dto.request.RegisterRequest;
import com.mathan.nimbusvault.dto.response.AuthResponse;
import com.mathan.nimbusvault.entity.ActivityType;
import com.mathan.nimbusvault.entity.EmailVerificationToken;
import com.mathan.nimbusvault.entity.MobileVerificationOtp;
import com.mathan.nimbusvault.entity.RefreshToken;
import com.mathan.nimbusvault.entity.User;
import com.mathan.nimbusvault.exception.InvalidCredentialsException;
import com.mathan.nimbusvault.exception.RateLimitExceededException;
import com.mathan.nimbusvault.repository.EmailVerificationTokenRepository;
import com.mathan.nimbusvault.repository.MobileVerificationOtpRepository;
import com.mathan.nimbusvault.repository.PasswordResetOtpRepository;
import com.mathan.nimbusvault.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private PasswordResetOtpRepository passwordResetOtpRepository;

    @Mock
    private MobileVerificationOtpRepository mobileVerificationOtpRepository;

    @Mock
    private MailService mailService;

    @Mock
    private SmsService smsService;

    @Mock
    private RateLimitService rateLimitService;

    @Mock
    private EmailVerificationTokenRepository emailVerificationTokenRepository;

    @Mock
    private ActivityLogService activityLogService;

    @InjectMocks
    private AuthService authService;

    // LOGIN TESTS

    @Test
    void login_shouldReturnAuthResponse_whenCredentialsAreValid() {

        String email = "test@example.com";
        String password = "Password@123";

        LoginRequest request = mock(LoginRequest.class);

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail(email);
        user.setPassword("encodedPassword");
        user.setEnabled(true);
        user.setEmailVerified(true);
        user.setMobileVerified(true);

        RefreshToken refreshToken = mock(RefreshToken.class);

        when(request.getEmail()).thenReturn(email);
        when(request.getPassword()).thenReturn(password);

        when(rateLimitService.allowLoginAttempt()).thenReturn(true);

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(password, "encodedPassword"))
                .thenReturn(true);

        when(jwtService.generateToken(email))
                .thenReturn("access-token");

        when(refreshTokenService.createRefreshToken(user))
                .thenReturn(refreshToken);

        when(refreshToken.getToken()).thenReturn("refresh-token");

        AuthResponse response = authService.login(request);

        assertNotNull(response);

        verify(activityLogService).logActivity(
                user,
                ActivityType.LOGIN,
                "User logged in successfully");
    }

    @Test
    void login_shouldThrowException_whenRateLimitExceeded() {

        LoginRequest request = mock(LoginRequest.class);

        when(rateLimitService.allowLoginAttempt()).thenReturn(false);

        assertThrows(
                RateLimitExceededException.class,
                () -> authService.login(request));

        verifyNoInteractions(userRepository);
    }

    @Test
    void login_shouldThrowException_whenUserNotFound() {

        String email = "unknown@example.com";

        LoginRequest request = mock(LoginRequest.class);

        when(request.getEmail()).thenReturn(email);

        when(rateLimitService.allowLoginAttempt()).thenReturn(true);

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.empty());

        assertThrows(
                InvalidCredentialsException.class,
                () -> authService.login(request));

        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void login_shouldThrowException_whenPasswordIsIncorrect() {

        String email = "test@example.com";

        LoginRequest request = mock(LoginRequest.class);

        User user = new User();
        user.setEmail(email);
        user.setPassword("encodedPassword");
        user.setEnabled(true);
        user.setEmailVerified(true);
        user.setMobileVerified(true);

        when(request.getEmail()).thenReturn(email);
        when(request.getPassword()).thenReturn("WrongPassword");

        when(rateLimitService.allowLoginAttempt()).thenReturn(true);

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(
                "WrongPassword", "encodedPassword"))
                .thenReturn(false);

        assertThrows(
                InvalidCredentialsException.class,
                () -> authService.login(request));

        verifyNoInteractions(
                jwtService,
                refreshTokenService,
                activityLogService);
    }

    @Test
    void login_shouldThrowException_whenAccountIsDisabled() {

        String email = "test@example.com";

        LoginRequest request = mock(LoginRequest.class);

        User user = new User();
        user.setEmail(email);
        user.setEnabled(false);

        when(request.getEmail()).thenReturn(email);

        when(rateLimitService.allowLoginAttempt()).thenReturn(true);

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        assertThrows(
                RuntimeException.class,
                () -> authService.login(request));
    }

    @Test
    void login_shouldThrowException_whenEmailIsNotVerified() {

        String email = "test@example.com";

        LoginRequest request = mock(LoginRequest.class);

        User user = new User();
        user.setEmail(email);
        user.setEnabled(true);
        user.setEmailVerified(false);

        when(request.getEmail()).thenReturn(email);

        when(rateLimitService.allowLoginAttempt()).thenReturn(true);

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        assertThrows(
                RuntimeException.class,
                () -> authService.login(request));

        verifyNoInteractions(passwordEncoder);
    }

    // REGISTRATION TESTS

    @Test
    void register_shouldSaveUserAndSendVerificationEmail() {

        RegisterRequest request = mock(RegisterRequest.class);

        when(request.getEmail()).thenReturn("test@example.com");
        when(request.getMobileNumber()).thenReturn("9876543210");
        when(request.getPassword()).thenReturn("Password@123");
        when(request.getName()).thenReturn("Test User");

        when(userRepository.existsByEmail("test@example.com"))
                .thenReturn(false);

        when(userRepository.existsByMobileNumber("9876543210"))
                .thenReturn(false);

        when(passwordEncoder.encode("Password@123"))
                .thenReturn("encodedPassword");

        User savedUser = new User();
        savedUser.setId(UUID.randomUUID());
        savedUser.setEmail("test@example.com");
        savedUser.setMobileNumber("9876543210");

        when(userRepository.save(any(User.class)))
                .thenReturn(savedUser);

        authService.register(request);

        verify(userRepository).save(any(User.class));

        verify(emailVerificationTokenRepository)
                .save(any(EmailVerificationToken.class));

        verify(mailService)
                .sendEmailVerification(
                        eq("test@example.com"),
                        anyString());

        verify(mobileVerificationOtpRepository)
                .save(any(MobileVerificationOtp.class));

        verify(smsService)
                .sendOtp(eq("9876543210"), anyString());
    }

    @Test
    void register_shouldThrowException_whenEmailAlreadyExists() {

        RegisterRequest request = mock(RegisterRequest.class);

        when(request.getEmail()).thenReturn("test@example.com");

        when(userRepository.existsByEmail("test@example.com"))
                .thenReturn(true);

        assertThrows(
                RuntimeException.class,
                () -> authService.register(request));

        verify(userRepository, never()).save(any(User.class));

        verifyNoInteractions(passwordEncoder, mailService);
    }
}
