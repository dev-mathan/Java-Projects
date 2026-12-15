
package com.mathan.nimbusvault.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.mathan.nimbusvault.entity.GoogleLinkOtp;

import jakarta.persistence.LockModeType;

public interface GoogleLinkOtpRepository
        extends JpaRepository<GoogleLinkOtp, UUID> {

    // Find all unused OTPs for this user and Google account.
    List<GoogleLinkOtp> findByUser_IdAndGoogleIdAndUsedFalse(
            UUID userId,
            String googleId);

    // Lock unused OTP records during verification.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT g
            FROM GoogleLinkOtp g
            WHERE g.user.id = :userId
              AND g.googleId = :googleId
              AND g.used = false
            ORDER BY g.createdAt DESC
            """)
    List<GoogleLinkOtp> findUnusedOtpsForUpdate(
            @Param("userId") UUID userId,
            @Param("googleId") String googleId);
}
