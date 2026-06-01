package com.anemiaguard.auth.application.port.output;

import com.anemiaguard.auth.domain.model.RefreshToken;

import java.util.Optional;

public interface RefreshTokenRepositoryPort {

    RefreshToken save(RefreshToken token);

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    // Marca todos los refresh tokens activos del usuario como revocados
    void revokeAllByUserId(Long userId, String reason);

    void deleteExpired();
}
