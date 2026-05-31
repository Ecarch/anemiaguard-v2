package com.anemiaguard.patient.application.referral;

import com.anemiaguard.patient.domain.ia.event.RiskClassifiedEvent;
import com.anemiaguard.patient.domain.referral.Referral;
import com.anemiaguard.patient.domain.referral.ReferralFactory;
import com.anemiaguard.patient.infrastructure.persistence.ia.RiskClassificationRepository;
import com.anemiaguard.patient.infrastructure.persistence.referral.ReferralRepository;
import com.anemiaguard.patient.infrastructure.persistence.visit.VisitRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class CrearDerivacionUseCase {

    private final RiskClassificationRepository riskRepo;
    private final VisitRepository visitRepo;
    private final ReferralRepository referralRepo;

    @EventListener
    @Transactional
    public void onRiskClassified(RiskClassifiedEvent event) {
        if (!event.riskLevel().requiereDerivacion()) return;

        var rc = riskRepo.findById(event.classificationId()).orElse(null);
        var visit = visitRepo.findById(event.visitId()).orElse(null);

        if (rc == null || visit == null) {
            log.warn("No se encontró RC {} o Visit {} para derivación",
                    event.classificationId(), event.visitId());
            return;
        }

        Referral referral = ReferralFactory.fromRiskClassification(rc, visit);
        referralRepo.save(referral);
        log.info("Derivación creada para visita {} con riesgo {}", event.visitId(), event.riskLevel());
    }
}
