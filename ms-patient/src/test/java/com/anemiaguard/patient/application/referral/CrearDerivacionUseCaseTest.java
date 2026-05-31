package com.anemiaguard.patient.application.referral;

import com.anemiaguard.patient.domain.ia.RiskClassification;
import com.anemiaguard.patient.domain.ia.RiskLevel;
import com.anemiaguard.patient.domain.ia.event.RiskClassifiedEvent;
import com.anemiaguard.patient.domain.referral.Referral;
import com.anemiaguard.patient.domain.visit.Visit;
import com.anemiaguard.patient.domain.visit.VisitStatus;
import com.anemiaguard.patient.infrastructure.persistence.ia.RiskClassificationRepository;
import com.anemiaguard.patient.infrastructure.persistence.referral.ReferralRepository;
import com.anemiaguard.patient.infrastructure.persistence.visit.VisitRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CrearDerivacionUseCaseTest {

    @Mock RiskClassificationRepository riskRepo;
    @Mock VisitRepository visitRepo;
    @Mock ReferralRepository referralRepo;
    @InjectMocks CrearDerivacionUseCase useCase;

    @Test
    void altoRiesgo_creaDerivacion() {
        var visitId = UUID.randomUUID();
        var classId = UUID.randomUUID();
        var event = new RiskClassifiedEvent(visitId, classId, RiskLevel.ALTO);

        var rc = RiskClassification.builder().id(classId).visitId(visitId)
                .riskLevel(RiskLevel.ALTO).determinantFactors("[]").normativeFragments("[]").build();
        var visit = Visit.builder().id(visitId).promotorId(UUID.randomUUID())
                .childId(UUID.randomUUID()).visitDate(LocalDate.now()).status(VisitStatus.COMPLETADO).build();

        when(riskRepo.findById(classId)).thenReturn(Optional.of(rc));
        when(visitRepo.findById(visitId)).thenReturn(Optional.of(visit));
        when(referralRepo.save(any(Referral.class))).thenAnswer(i -> i.getArgument(0));

        useCase.onRiskClassified(event);

        verify(referralRepo).save(any(Referral.class));
    }

    @Test
    void bajoRiesgo_noCreaPersistencia() {
        var event = new RiskClassifiedEvent(UUID.randomUUID(), UUID.randomUUID(), RiskLevel.BAJO);

        useCase.onRiskClassified(event);

        verifyNoInteractions(riskRepo, visitRepo, referralRepo);
    }

    @Test
    void rcNoEncontrado_noCreaPersistencia() {
        var visitId = UUID.randomUUID();
        var classId = UUID.randomUUID();
        var event = new RiskClassifiedEvent(visitId, classId, RiskLevel.ALTO);

        when(riskRepo.findById(classId)).thenReturn(Optional.empty());

        useCase.onRiskClassified(event);

        verify(referralRepo, never()).save(any());
    }
}
