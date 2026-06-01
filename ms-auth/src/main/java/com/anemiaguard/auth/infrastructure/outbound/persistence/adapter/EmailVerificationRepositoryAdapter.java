package com.anemiaguard.auth.infrastructure.outbound.persistence.adapter;

import com.anemiaguard.auth.application.port.output.EmailVerificationRepositoryPort;
import com.anemiaguard.auth.domain.model.EmailVerification;
import com.anemiaguard.auth.infrastructure.outbound.persistence.entity.EmailVerificationJpaEntity;
import com.anemiaguard.auth.infrastructure.outbound.persistence.repository.EmailVerificationJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class EmailVerificationRepositoryAdapter implements EmailVerificationRepositoryPort {

    private final EmailVerificationJpaRepository jpaRepository;

    @Override
    public EmailVerification save(EmailVerification verification) {
        EmailVerificationJpaEntity entity;
        if (verification.id() != null) {
            entity = jpaRepository.findById(verification.id())
                    .orElseThrow(() -> new IllegalStateException("Verification not found: " + verification.id()));
        } else {
            entity = new EmailVerificationJpaEntity();
            entity.setCreatedAt(OffsetDateTime.now());
            entity.setCreatedBy(verification.userId());
        }
        entity.setUserId(verification.userId());
        entity.setEmail(verification.email());
        entity.setCodeHash(verification.codeHash());
        entity.setExpiresAt(verification.expiresAt());
        entity.setVerifiedAt(verification.verifiedAt());

        return toDomain(jpaRepository.save(entity));
    }

    @Override
    public Optional<EmailVerification> findPendingByUserId(Long userId) {
        return jpaRepository
                .findFirstByUserIdAndVerifiedAtIsNullAndDeletedAtIsNullOrderByCreatedAtDesc(userId)
                .map(this::toDomain);
    }

    @Override
    public void deleteByUserId(Long userId) {
        jpaRepository.softDeleteByUserId(userId);
    }

    private EmailVerification toDomain(EmailVerificationJpaEntity e) {
        return new EmailVerification(e.getId(), e.getUserId(), e.getEmail(),
                e.getCodeHash(), e.getExpiresAt(), e.getVerifiedAt(), e.getCreatedAt());
    }
}
