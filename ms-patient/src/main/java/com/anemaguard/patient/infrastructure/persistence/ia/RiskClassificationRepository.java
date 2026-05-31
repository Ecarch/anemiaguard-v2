package com.anemaguard.patient.infrastructure.persistence.ia;

import com.anemaguard.patient.domain.ia.RiskClassification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface RiskClassificationRepository extends JpaRepository<RiskClassification, UUID> {
    Optional<RiskClassification> findByVisitId(UUID visitId);
}
