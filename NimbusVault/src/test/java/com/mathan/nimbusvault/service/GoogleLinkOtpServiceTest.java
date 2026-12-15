
package com.mathan.nimbusvault.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.security.crypto.password.PasswordEncoder;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;

import com.mathan.nimbusvault.entity.GoogleLinkOtp;
import com.mathan.nimbusvault.entity.User;
import com.mathan.nimbusvault.entity.UserAuthProvider;
import com.mathan.nimbusvault.enums.AuthProvider;
import com.mathan.nimbusvault.repository.GoogleLinkOtpRepository;
import com.mathan.nimbusvault.repository.UserAuthProviderRepository;
import com.mathan.nimbusvault.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class GoogleLinkOtpServiceTest {

    private static final String EMAIL = "test@example.com";
    private static final String GOOGLE_ID = "google-test-123";
    private static final String ID_TOKEN = "mock-google-id-token";

    @Mock
    private GoogleTokenService googleTokenService;

    @Mock
    private GoogleLinkOtpRepository googleLinkOtpRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserAuthProviderRepository userAuthProviderRepository;

    @Mock
    private MailService mailService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private GoogleLinkOtpService googleLinkOtpService;

    private User user;

    private GoogleIdToken.Payload payload;

    @BeforeEach
    void setUp() throws Exception {

        user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail(EMAIL);
        user.setAuthProvider(AuthProvider.LOCAL);
        user.setEnabled(true);
        user.setEmailVerified(true);

        payload = new GoogleIdToken.Payload();
        payload.setSubject(GOOGLE_ID);
        payload.setEmail("google@example.com");
        payload.setEmailVerified(true);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        EMAIL,
                        null,
                        List.of()
                )
        );

        when(googleTokenService.verify(ID_TOKEN))
                .thenReturn(payload);

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));

        when(userRepository.findByIdForUpdate(user.getId()))
                .thenReturn(Optional.of(user));

        when(userAuthProviderRepository.findByProviderAndProviderId(
                AuthProvider.GOOGLE, GOOGLE_ID))
                .thenReturn(Optional.empty());
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private GoogleLinkOtp createOtp(
            String hashedOtp,
            int attempts,
            boolean used,
            LocalDateTime expiryDate) {

        GoogleLinkOtp otp = new GoogleLinkOtp();

        otp.setId(UUID.randomUUID());
        otp.setUser(user);
        otp.setGoogleId(GOOGLE_ID);
        otp.setOtp(hashedOtp);
        otp.setAttempts(attempts);
        otp.setUsed(used);
        otp.setExpiryDate(expiryDate);

        return otp;
    }

    @Test
    void sendGoogleLinkOtpShouldGenerateAndStoreHashedOtp()
            throws Exception {

        when(googleLinkOtpRepository
                .findByUser_IdAndGoogleIdAndUsedFalse(
                        user.getId(), GOOGLE_ID))
                .thenReturn(List.of());

        when(passwordEncoder.encode(anyString()))
                .thenReturn("bcrypt-hashed-otp");

        String result =
                googleLinkOtpService.sendGoogleLinkOtp(ID_TOKEN);

        assertEquals(
                "Google account linking OTP sent successfully",
                result
        );

        ArgumentCaptor<GoogleLinkOtp> captor =
                ArgumentCaptor.forClass(GoogleLinkOtp.class);

        verify(googleLinkOtpRepository).save(captor.capture());

        GoogleLinkOtp savedOtp = captor.getValue();

        assertEquals("bcrypt-hashed-otp", savedOtp.getOtp());
        assertEquals(GOOGLE_ID, savedOtp.getGoogleId());
        assertEquals(user.getId(), savedOtp.getUser().getId());
        assertEquals(0, savedOtp.getAttempts());
        assertFalse(savedOtp.isUsed());

        assertTrue(
                savedOtp.getExpiryDate().isAfter(LocalDateTime.now())
        );

        verify(mailService).sendGoogleLinkOtp(
                eq(EMAIL),
                argThat(otp -> otp != null && otp.matches("\\d{6}"))
        );
    }

    @Test
    void sendGoogleLinkOtpShouldInvalidatePreviousOtp()
            throws Exception {

        GoogleLinkOtp previousOtp = createOtp(
                "old-hash",
                0,
                false,
                LocalDateTime.now().plusMinutes(5)
        );

        when(googleLinkOtpRepository
                .findByUser_IdAndGoogleIdAndUsedFalse(
                        user.getId(), GOOGLE_ID))
                .thenReturn(List.of(previousOtp));

        when(passwordEncoder.encode(anyString()))
                .thenReturn("new-hash");

        googleLinkOtpService.sendGoogleLinkOtp(ID_TOKEN);

        assertTrue(previousOtp.isUsed());

        verify(googleLinkOtpRepository)
                .saveAll(List.of(previousOtp));

        verify(googleLinkOtpRepository).save(any(GoogleLinkOtp.class));
    }

    @Test
    void verifyGoogleLinkOtpShouldSuccessfullyLinkGoogleAccount()
            throws Exception {

        GoogleLinkOtp otp = createOtp(
                "bcrypt-hash",
                0,
                false,
                LocalDateTime.now().plusMinutes(5)
        );

        when(googleLinkOtpRepository.findUnusedOtpsForUpdate(
                user.getId(), GOOGLE_ID))
                .thenReturn(List.of(otp));

        when(passwordEncoder.matches("123456", "bcrypt-hash"))
                .thenReturn(true);

        String result =
                googleLinkOtpService.verifyGoogleLinkOtp(
                        ID_TOKEN, "123456"
                );

        assertEquals(
                "Google account linked successfully",
                result
        );

        assertTrue(otp.isUsed());

        ArgumentCaptor<UserAuthProvider> captor =
                ArgumentCaptor.forClass(UserAuthProvider.class);

        verify(userAuthProviderRepository).save(captor.capture());

        UserAuthProvider savedProvider = captor.getValue();

        assertEquals(AuthProvider.GOOGLE, savedProvider.getProvider());
        assertEquals(GOOGLE_ID, savedProvider.getProviderId());
        assertEquals(user.getId(), savedProvider.getUser().getId());
    }

    @Test
    void verifyGoogleLinkOtpShouldRejectIncorrectOtp()
            throws Exception {

        GoogleLinkOtp otp = createOtp(
                "bcrypt-hash",
                0,
                false,
                LocalDateTime.now().plusMinutes(5)
        );

        when(googleLinkOtpRepository.findUnusedOtpsForUpdate(
                user.getId(), GOOGLE_ID))
                .thenReturn(List.of(otp));

        when(passwordEncoder.matches("111111", "bcrypt-hash"))
                .thenReturn(false);

        assertThrows(
                IllegalArgumentException.class,
                () -> googleLinkOtpService.verifyGoogleLinkOtp(
                        ID_TOKEN, "111111"
                )
        );

        assertEquals(1, otp.getAttempts());
        assertFalse(otp.isUsed());

        verify(googleLinkOtpRepository).saveAll(List.of(otp));

        verify(userAuthProviderRepository, never())
                .save(any(UserAuthProvider.class));
    }

    @Test
    void verifyGoogleLinkOtpShouldLockAfterFiveIncorrectAttempts()
            throws Exception {

        GoogleLinkOtp otp = createOtp(
                "bcrypt-hash",
                4,
                false,
                LocalDateTime.now().plusMinutes(5)
        );

        when(googleLinkOtpRepository.findUnusedOtpsForUpdate(
                user.getId(), GOOGLE_ID))
                .thenReturn(List.of(otp));

        when(passwordEncoder.matches("111111", "bcrypt-hash"))
                .thenReturn(false);

        assertThrows(
                IllegalArgumentException.class,
                () -> googleLinkOtpService.verifyGoogleLinkOtp(
                        ID_TOKEN, "111111"
                )
        );

        assertEquals(5, otp.getAttempts());
        assertTrue(otp.isUsed());

        verify(googleLinkOtpRepository).saveAll(List.of(otp));
    }

    @Test
    void verifyGoogleLinkOtpShouldRejectExpiredOtp()
            throws Exception {

        GoogleLinkOtp otp = createOtp(
                "bcrypt-hash",
                0,
                false,
                LocalDateTime.now().minusMinutes(1)
        );

        when(googleLinkOtpRepository.findUnusedOtpsForUpdate(
                user.getId(), GOOGLE_ID))
                .thenReturn(List.of(otp));

        assertThrows(
                IllegalArgumentException.class,
                () -> googleLinkOtpService.verifyGoogleLinkOtp(
                        ID_TOKEN, "123456"
                )
        );

        assertTrue(otp.isUsed());

        verify(googleLinkOtpRepository).saveAll(List.of(otp));

        verify(passwordEncoder, never())
                .matches(anyString(), anyString());
    }

    @Test
    void verifyGoogleLinkOtpShouldRejectReusedOtp()
            throws Exception {

        when(googleLinkOtpRepository.findUnusedOtpsForUpdate(
                user.getId(), GOOGLE_ID))
                .thenReturn(List.of());

        assertThrows(
                IllegalArgumentException.class,
                () -> googleLinkOtpService.verifyGoogleLinkOtp(
                        ID_TOKEN, "123456"
                )
        );

        verify(userAuthProviderRepository, never())
                .save(any(UserAuthProvider.class));
    }

    @Test
    void verifyGoogleLinkOtpShouldRejectInvalidOtpFormat()
            throws Exception {

        GoogleLinkOtp otp = createOtp(
                "bcrypt-hash",
                0,
                false,
                LocalDateTime.now().plusMinutes(5)
        );

        when(googleLinkOtpRepository.findUnusedOtpsForUpdate(
                user.getId(), GOOGLE_ID))
                .thenReturn(List.of(otp));

        assertThrows(
                IllegalArgumentException.class,
                () -> googleLinkOtpService.verifyGoogleLinkOtp(
                        ID_TOKEN, "abc"
                )
        );

        assertEquals(1, otp.getAttempts());

        verify(passwordEncoder, never())
                .matches(anyString(), anyString());
    }
}
