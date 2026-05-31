package com.anemiaguard.patient.domain.referral;

import com.anemiaguard.patient.domain.ia.RiskClassification;
import com.anemiaguard.patient.domain.ia.RiskLevel;
import com.anemiaguard.patient.domain.shared.DomainException;
import com.anemiaguard.patient.domain.visit.Visit;
import com.anemiaguard.patient.domain.visit.VisitStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReferralFactoryTest {

    @Test
    void altoRequiereDerivacion_creaReferral() {
        var visitId = UUID.randomUUID();
        var promotorId = UUID.randomUUID();
        var visit = Visit.builder().id(visitId).promotorId(promotorId)
                .childId(UUID.randomUUID()).visitDate(LocalDate.now())
                .status(VisitStatus.COMPLETADO).build();
        var rc = RiskClassification.builder()
                .id(UUID.randomUUID()).visitId(visitId)
                .riskLevel(RiskLevel.ALTO)
                .determinantFactors("[]").normativeFragments("[]")
                .build();

        Referral referral = ReferralFactory.fromRiskClassification(rc, visit);

        assertThat(referral.getVisitId()).isEqualTo(visitId);
        assertThat(referral.getReferredById()).isEqualTo(promotorId);
        assertThat(referral.getStatus()).isEqualTo(ReferralStatus.PENDIENTE);
    }

    @Test
    void bajoNoRequiereDerivacion_lanzaException() {
        var visit = Visit.builder().id(UUID.randomUUID()).promotorId(UUID.randomUUID())
                .childId(UUID.randomUUID()).visitDate(LocalDate.now())
                .status(VisitStatus.COMPLETADO).build();
        var rc = RiskClassification.builder()
                .id(UUID.randomUUID()).visitId(visit.getId())
                .riskLevel(RiskLevel.BAJO)
                .determinantFactors("[]").normativeFragments("[]")
                .build();

        assertThatThrownBy(() -> ReferralFactory.fromRiskClassification(rc, visit))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("ALTO");
    }
}
