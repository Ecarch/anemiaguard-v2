package com.anemiaguard.auth.infrastructure.outbound.persistence.adapter;

import com.anemiaguard.auth.application.port.output.PasswordResetTokenRepositoryPort;
import com.anemiaguard.auth.domain.model.PasswordResetToken;
import com.anemiaguard.auth.infrastructure.outbound.persistence.entity.PasswordResetTokenJpaEntity;
import com.anemiaguard.auth.infrastructure.outbound.persistence.repository.PasswordResetTokenJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class PasswordResetTokenRepositoryAdapter implements PasswordResetTokenRepositoryPort {

    private final PasswordResetTokenJpaRepository jpaRepository;

    @Override
    public PasswordResetToken save(PasswordResetToken token) {
        PasswordResetTokenJpaEntity entity;
        if (token.id() != null) {
            entity = jpaRepository.findById(token.id())
                    .orElseThrow(() -> new IllegalStateException("Token not found: " + token.id()));
        } else {
            entity = new PasswordResetTokenJpaEntity();
            entity.setCreatedAt(OffsetDateTime.now());
            entity.setCreatedBy(token.userId());
        }
        entity.setUserId(token.userId());
        entity.setTokenHash(token.tokenHash());
        entity.setExpiresAt(token.expiresAt());
        entity.setUsedAt(token.usedAt());

        return toDomain(jpaRepository.save(entity));
    }

    @Override
    public Optional<PasswordResetToken> findByTokenHash(String tokenHash) {
        return jpaRepository.findByTokenHashAndDeletedAtIsNull(tokenHash)
                .map(this::toDomain);
    }

    @Override
    public void deleteByUserId(Long userId) {
        jpaRepository.softDeleteByUserId(userId);
    }

    private PasswordResetToken toDomain(PasswordResetTokenJpaEntity e) {
        return new PasswordResetToken(e.getId(), e.getUserId(), e.getTokenHash(),
                e.getExpiresAt(), e.getUsedAt(), e.getCreatedAt());
    }
}
