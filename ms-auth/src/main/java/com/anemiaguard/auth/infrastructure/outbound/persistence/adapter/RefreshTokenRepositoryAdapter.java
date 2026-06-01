package com.anemiaguard.auth.infrastructure.outbound.persistence.adapter;

import com.anemiaguard.auth.application.port.output.RefreshTokenRepositoryPort;
import com.anemiaguard.auth.domain.model.RefreshToken;
import com.anemiaguard.auth.infrastructure.outbound.persistence.entity.RefreshTokenJpaEntity;
import com.anemiaguard.auth.infrastructure.outbound.persistence.repository.RefreshTokenJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class RefreshTokenRepositoryAdapter implements RefreshTokenRepositoryPort {

    private final RefreshTokenJpaRepository jpaRepository;

    @Override
    public RefreshToken save(RefreshToken token) {
        RefreshTokenJpaEntity entity;

        if (token.id() == null) {
            entity = new RefreshTokenJpaEntity();
            entity.setCreatedAt(OffsetDateTime.now());
            entity.setCreatedBy(token.userId());
        } else {
            entity = jpaRepository.findById(token.id())
                .orElseThrow(() -> new IllegalStateException("refresh token not found: " + token.id()));
            entity.setUpdatedAt(OffsetDateTime.now());
            entity.setUpdatedBy(token.userId());
        }

        entity.setUserId(token.userId());
        entity.setTokenHash(token.tokenHash());
        entity.setDeviceInfo(token.deviceInfo());
        entity.setIpAddress(token.ipAddress());
        entity.setExpiresAt(token.expiresAt());
        entity.setUsedAt(token.usedAt());
        entity.setRevokedAt(token.revokedAt());
        entity.setRevokeReason(token.revokeReason());

        return toDomain(jpaRepository.save(entity));
    }

    @Override
    public Optional<RefreshToken> findByTokenHash(String tokenHash) {
        return jpaRepository.findByTokenHashAndDeletedAtIsNull(tokenHash).map(this::toDomain);
    }

    @Override
    public void revokeAllByUserId(Long userId, String reason) {
        jpaRepository.revokeAllActiveByUserId(userId, reason, OffsetDateTime.now());
    }

    @Override
    public void deleteExpired() {
        jpaRepository.deleteExpiredBefore(OffsetDateTime.now());
    }

    private RefreshToken toDomain(RefreshTokenJpaEntity e) {
        return new RefreshToken(e.getId(), e.getUserId(), e.getTokenHash(),
                                e.getDeviceInfo(), e.getIpAddress(), e.getExpiresAt(),
                                e.getUsedAt(), e.getRevokedAt(), e.getRevokeReason(),
                                e.getCreatedAt());
    }
}
