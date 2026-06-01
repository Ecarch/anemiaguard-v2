package com.anemiaguard.auth.infrastructure.outbound.persistence.repository;

import com.anemiaguard.auth.infrastructure.outbound.persistence.entity.ApiErrorJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.List;

public interface ApiErrorJpaRepository extends JpaRepository<ApiErrorJpaEntity, Long> {

    List<ApiErrorJpaEntity> findByOccurredAtBetweenOrderByOccurredAtDesc(
            OffsetDateTime from, OffsetDateTime to);

    List<ApiErrorJpaEntity> findByStatusCodeAndOccurredAtBetweenOrderByOccurredAtDesc(
            int statusCode, OffsetDateTime from, OffsetDateTime to);
}
