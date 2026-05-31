package com.anemiaguard.patient.infrastructure.persistence.visit;

import com.anemiaguard.patient.domain.visit.Visit;
import com.anemiaguard.patient.domain.visit.VisitStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VisitRepository extends JpaRepository<Visit, UUID> {
    List<Visit> findByChildIdOrderByVisitDateDesc(UUID childId);
    Optional<Visit> findBySyncUuid(UUID syncUuid);
    boolean existsBySyncUuid(UUID syncUuid);

    @Modifying
    @Query("UPDATE Visit v SET v.status = :status WHERE v.id = :id")
    void updateStatus(@Param("id") UUID id, @Param("status") VisitStatus status);
}
