package com.anemaguard.patient.infrastructure.persistence.child;

import com.anemaguard.patient.domain.child.HouseholdData;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface HouseholdDataRepository extends JpaRepository<HouseholdData, UUID> {
    Optional<HouseholdData> findByChildId(UUID childId);
}
