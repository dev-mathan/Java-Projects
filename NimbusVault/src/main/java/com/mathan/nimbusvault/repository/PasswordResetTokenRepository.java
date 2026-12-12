
package com.mathan.nimbusvault.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mathan.nimbusvault.entity.PasswordResetToken;

public interface PasswordResetTokenRepository
        extends JpaRepository<PasswordResetToken, UUID> {

    Optional<PasswordResetToken> findByToken(String token);

    Optional<PasswordResetToken>
    findFirstByUserIdAndVerifiedTrueAndUsedFalseOrderByCreatedAtDesc(
            UUID userId);

    List<PasswordResetToken> findByUserIdAndUsedFalse(UUID userId);
}
