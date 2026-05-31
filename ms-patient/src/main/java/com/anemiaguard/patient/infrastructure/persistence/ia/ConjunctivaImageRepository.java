package com.anemiaguard.patient.infrastructure.persistence.ia;

import com.anemiaguard.patient.domain.ia.ConjunctivaImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ConjunctivaImageRepository extends JpaRepository<ConjunctivaImage, UUID> {
    Optional<ConjunctivaImage> findByVisitId(UUID visitId);
}
