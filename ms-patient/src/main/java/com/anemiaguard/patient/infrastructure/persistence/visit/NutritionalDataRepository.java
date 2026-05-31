package com.anemiaguard.patient.infrastructure.persistence.visit;

import com.anemiaguard.patient.domain.visit.NutritionalData;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface NutritionalDataRepository extends JpaRepository<NutritionalData, UUID> {
    Optional<NutritionalData> findByVisitId(UUID visitId);
}
