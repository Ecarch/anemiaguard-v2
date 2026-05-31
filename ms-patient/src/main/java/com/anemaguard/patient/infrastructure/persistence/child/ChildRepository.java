package com.anemaguard.patient.infrastructure.persistence.child;

import com.anemaguard.patient.domain.child.Child;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.UUID;

public interface ChildRepository extends JpaRepository<Child, UUID>,
        JpaSpecificationExecutor<Child> {

    Page<Child> findByPromotorId(UUID promotorId, Pageable pageable);
}
