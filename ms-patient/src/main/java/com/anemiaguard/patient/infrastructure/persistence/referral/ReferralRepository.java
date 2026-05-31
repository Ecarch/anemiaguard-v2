package com.anemiaguard.patient.infrastructure.persistence.referral;

import com.anemiaguard.patient.domain.referral.Referral;
import com.anemiaguard.patient.domain.referral.ReferralStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ReferralRepository extends JpaRepository<Referral, UUID> {

    Page<Referral> findByStatus(ReferralStatus status, Pageable pageable);

    Page<Referral> findAllBy(Pageable pageable);

    List<Referral> findByVisitIdIn(List<UUID> visitIds);
}
