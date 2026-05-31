package com.anemiaguard.patient.domain.referral;

import com.anemiaguard.patient.domain.ia.RiskClassification;
import com.anemiaguard.patient.domain.shared.DomainException;
import com.anemiaguard.patient.domain.visit.Visit;

public final class ReferralFactory {

    private ReferralFactory() {}

    public static Referral fromRiskClassification(RiskClassification rc, Visit visit) {
        if (!rc.getRiskLevel().requiereDerivacion())
            throw new DomainException("referral.invalid",
                    "Solo se deriva cuando el risk level es ALTO");
        return Referral.builder()
                .visitId(visit.getId())
                .classificationId(rc.getId())
                .referredById(visit.getPromotorId())
                .referralReason("Clasificación IA: riesgo " + rc.getRiskLevel().name())
                .status(ReferralStatus.PENDIENTE)
                .build();
    }
}
