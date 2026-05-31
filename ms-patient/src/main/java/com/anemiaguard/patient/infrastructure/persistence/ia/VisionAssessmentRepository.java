package com.anemiaguard.patient.infrastructure.persistence.ia;

import com.anemiaguard.patient.domain.ia.VisionAssessment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface VisionAssessmentRepository extends JpaRepository<VisionAssessment, UUID> {
    Optional<VisionAssessment> findByVisitId(UUID visitId);
}
