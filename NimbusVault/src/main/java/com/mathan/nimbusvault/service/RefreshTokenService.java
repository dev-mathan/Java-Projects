
package com.mathan.nimbusvault.service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mathan.nimbusvault.entity.RefreshToken;
import com.mathan.nimbusvault.entity.User;
import com.mathan.nimbusvault.exception.InvalidCredentialsException;
import com.mathan.nimbusvault.repository.RefreshTokenRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;

    private final SecureRandom secureRandom = new SecureRandom();

    // =========================================================
    // CREATE REFRESH TOKEN
    // =========================================================

    @Transactional
    public RefreshToken createRefreshToken(User user) {

        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new InvalidCredentialsException(
                    "Account is disabled"
            );
        }

        byte[] randomBytes = new byte[32];

        secureRandom.nextBytes(randomBytes);

        String tokenValue = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);

        RefreshToken refreshToken = new RefreshToken();

        refreshToken.setToken(tokenValue);
        refreshToken.setUser(user);
        refreshToken.setExpiryDate(
                LocalDateTime.now().plusDays(7)
        );
        refreshToken.setRevoked(false);

        return refreshTokenRepository.save(refreshToken);
    }

    // =========================================================
    // VERIFY REFRESH TOKEN
    // =========================================================

    @Transactional(readOnly = true)
    public RefreshToken verifyRefreshToken(String token) {

        if (token == null || token.isBlank()) {
            throw new InvalidCredentialsException(
                    "Refresh token is required"
            );
        }

        RefreshToken refreshToken =
                refreshTokenRepository.findByToken(token)
                        .orElseThrow(() ->
                                new InvalidCredentialsException(
                                        "Invalid refresh token"
                                )
                        );

        if (refreshToken.isRevoked()) {
            throw new InvalidCredentialsException(
                    "Refresh token has been revoked"
            );
        }

        if (refreshToken.getExpiryDate() == null ||
                !refreshToken.getExpiryDate()
                        .isAfter(LocalDateTime.now())) {

            throw new InvalidCredentialsException(
                    "Refresh token has expired"
            );
        }

        User user = refreshToken.getUser();

        if (user == null ||
                !Boolean.TRUE.equals(user.getEnabled())) {

            throw new InvalidCredentialsException(
                    "Account is disabled or unavailable"
            );
        }

        return refreshToken;
    }

    // =========================================================
    // REVOKE REFRESH TOKEN
    // =========================================================

    @Transactional
    public void revokeRefreshToken(RefreshToken refreshToken) {

        if (refreshToken == null) {
            throw new InvalidCredentialsException(
                    "Invalid refresh token"
            );
        }

        if (!refreshToken.isRevoked()) {

            refreshToken.setRevoked(true);

            refreshTokenRepository.save(refreshToken);
        }
    }
}
