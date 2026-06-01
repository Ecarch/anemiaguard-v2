package com.anemiaguard.auth.infrastructure.outbound.persistence.repository;

import com.anemiaguard.auth.infrastructure.outbound.persistence.entity.AuditLogJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogJpaRepository extends JpaRepository<AuditLogJpaEntity, Long> {
    // Solo INSERT — no se necesitan queries adicionales en este sistema básico
}
