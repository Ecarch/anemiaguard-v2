package com.anemiaguard.auth.infrastructure.outbound.persistence.adapter;

import com.anemiaguard.auth.application.port.output.LoginSessionRepositoryPort;
import com.anemiaguard.auth.domain.model.LoginSession;
import com.anemiaguard.auth.infrastructure.outbound.persistence.entity.LoginSessionJpaEntity;
import com.anemiaguard.auth.infrastructure.outbound.persistence.repository.LoginSessionJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class LoginSessionRepositoryAdapter implements LoginSessionRepositoryPort {

    private final LoginSessionJpaRepository jpaRepository;

    @Override
    public void save(LoginSession session) {
        LoginSessionJpaEntity entity = new LoginSessionJpaEntity();
        entity.setUserId(session.userId());
        entity.setEmail(session.email());
        entity.setIpAddress(session.ipAddress());
        entity.setDeviceInfo(session.deviceInfo());
        entity.setOccurredAt(session.occurredAt() != null ? session.occurredAt() : OffsetDateTime.now());
        jpaRepository.save(entity);
    }

    @Override
    public List<LoginSession> findByUserIdBetween(Long userId, OffsetDateTime from, OffsetDateTime to) {
        return jpaRepository
                .findByUserIdAndOccurredAtBetweenOrderByOccurredAtDesc(userId, from, to)
                .stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<LoginSession> findLastByUserId(Long userId) {
        return jpaRepository.findFirstByUserIdOrderByOccurredAtDesc(userId)
                .map(this::toDomain);
    }

    @Override
    public List<LoginSession> findAllBetween(OffsetDateTime from, OffsetDateTime to) {
        return jpaRepository.findByOccurredAtBetweenOrderByOccurredAtDesc(from, to)
                .stream().map(this::toDomain).toList();
    }

    private LoginSession toDomain(LoginSessionJpaEntity e) {
        return new LoginSession(e.getId(), e.getUserId(), e.getEmail(),
                e.getIpAddress(), e.getDeviceInfo(), e.getOccurredAt());
    }
}
