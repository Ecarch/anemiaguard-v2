package com.anemiaguard.auth.application.port.output;

import com.anemiaguard.auth.domain.model.PasswordResetToken;

import java.util.Optional;

public interface PasswordResetTokenRepositoryPort {

    PasswordResetToken save(PasswordResetToken token);

    Optional<PasswordResetToken> findByTokenHash(String tokenHash);

    // Removes all unused tokens for the user before issuing a new one
    void deleteByUserId(Long userId);
}
