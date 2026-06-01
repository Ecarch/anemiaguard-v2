package com.anemiaguard.auth.infrastructure.outbound.persistence.repository;

import com.anemiaguard.auth.infrastructure.outbound.persistence.entity.LoginSessionJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface LoginSessionJpaRepository extends JpaRepository<LoginSessionJpaEntity, Long> {

    List<LoginSessionJpaEntity> findByUserIdAndOccurredAtBetweenOrderByOccurredAtDesc(
            Long userId, OffsetDateTime from, OffsetDateTime to);

    Optional<LoginSessionJpaEntity> findFirstByUserIdOrderByOccurredAtDesc(Long userId);

    List<LoginSessionJpaEntity> findByOccurredAtBetweenOrderByOccurredAtDesc(
            OffsetDateTime from, OffsetDateTime to);
}
