package com.anemiaguard.auth.infrastructure.outbound.persistence.adapter;

import com.anemiaguard.auth.application.port.output.ApiErrorRepositoryPort;
import com.anemiaguard.auth.domain.model.ApiErrorEvent;
import com.anemiaguard.auth.infrastructure.outbound.persistence.entity.ApiErrorJpaEntity;
import com.anemiaguard.auth.infrastructure.outbound.persistence.repository.ApiErrorJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class ApiErrorRepositoryAdapter implements ApiErrorRepositoryPort {

    private final ApiErrorJpaRepository jpaRepository;

    @Override
    public void save(ApiErrorEvent event) {
        ApiErrorJpaEntity entity = new ApiErrorJpaEntity();
        entity.setUserId(event.userId());
        entity.setPath(event.path());
        entity.setMethod(event.method());
        entity.setStatusCode(event.statusCode());
        entity.setErrorCode(event.errorCode());
        entity.setMessage(event.message());
        entity.setIpAddress(event.ipAddress());
        entity.setOccurredAt(event.occurredAt() != null ? event.occurredAt() : OffsetDateTime.now());
        jpaRepository.save(entity);
    }

    @Override
    public List<ApiErrorEvent> findBetween(OffsetDateTime from, OffsetDateTime to) {
        return jpaRepository.findByOccurredAtBetweenOrderByOccurredAtDesc(from, to)
                .stream().map(this::toDomain).toList();
    }

    @Override
    public List<ApiErrorEvent> findByStatusCodeAndBetween(int statusCode, OffsetDateTime from,
                                                           OffsetDateTime to) {
        return jpaRepository
                .findByStatusCodeAndOccurredAtBetweenOrderByOccurredAtDesc(statusCode, from, to)
                .stream().map(this::toDomain).toList();
    }

    private ApiErrorEvent toDomain(ApiErrorJpaEntity e) {
        return new ApiErrorEvent(e.getId(), e.getUserId(), e.getPath(), e.getMethod(),
                e.getStatusCode(), e.getErrorCode(), e.getMessage(),
                e.getIpAddress(), e.getOccurredAt());
    }
}
