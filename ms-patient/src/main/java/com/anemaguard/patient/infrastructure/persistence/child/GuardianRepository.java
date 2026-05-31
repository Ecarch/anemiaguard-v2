package com.anemaguard.patient.infrastructure.persistence.child;

import com.anemaguard.patient.domain.child.Guardian;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface GuardianRepository extends JpaRepository<Guardian, UUID> {
    List<Guardian> findByChildId(UUID childId);
}
