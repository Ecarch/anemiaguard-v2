package com.anemiaguard.patient.application.visit;

import com.anemiaguard.patient.domain.ia.RiskClassification;
import com.anemiaguard.patient.domain.ia.RiskLevel;
import com.anemiaguard.patient.domain.shared.DomainException;
import com.anemiaguard.patient.domain.visit.Visit;
import com.anemiaguard.patient.domain.visit.VisitStatus;
import com.anemiaguard.patient.infrastructure.persistence.ia.ConjunctivaImageRepository;
import com.anemiaguard.patient.infrastructure.persistence.ia.RiskClassificationRepository;
import com.anemiaguard.patient.infrastructure.persistence.ia.VisionAssessmentRepository;
import com.anemiaguard.patient.infrastructure.persistence.visit.VisitRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConsultarResultadoIaUseCaseTest {

    @Mock VisitRepository visitRepo;
    @Mock ConjunctivaImageRepository imageRepo;
    @Mock VisionAssessmentRepository assessmentRepo;
    @Mock RiskClassificationRepository riskRepo;
    @InjectMocks ConsultarResultadoIaUseCase useCase;

    @Test
    void visitaNoExiste_lanzaException() {
        var visitId = UUID.randomUUID();
        when(visitRepo.findById(visitId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.execute(visitId))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("no encontrada");
    }

    @Test
    void sinDatosIA_retornaEstadoSinDatos() {
        var visitId = UUID.randomUUID();
        var visit = Visit.builder().id(visitId).childId(UUID.randomUUID())
                .promotorId(UUID.randomUUID()).visitDate(LocalDate.now())
                .status(VisitStatus.PENDIENTE).build();
        when(visitRepo.findById(visitId)).thenReturn(Optional.of(visit));
        when(imageRepo.findByVisitId(visitId)).thenReturn(Optional.empty());
        when(assessmentRepo.findByVisitId(visitId)).thenReturn(Optional.empty());
        when(riskRepo.findByVisitId(visitId)).thenReturn(Optional.empty());

        var result = useCase.execute(visitId);

        assertThat(result.estado()).isEqualTo("SIN_DATOS_IA");
        assertThat(result.riskLevel()).isNull();
    }

    @Test
    void conClasificacion_retornaEstadoClasificado() {
        var visitId = UUID.randomUUID();
        var visit = Visit.builder().id(visitId).childId(UUID.randomUUID())
                .promotorId(UUID.randomUUID()).visitDate(LocalDate.now())
                .status(VisitStatus.COMPLETADO).build();
        var rc = RiskClassification.builder().id(UUID.randomUUID()).visitId(visitId)
                .riskLevel(RiskLevel.MODERADO).determinantFactors("[]")
                .normativeFragments("[]").build();

        when(visitRepo.findById(visitId)).thenReturn(Optional.of(visit));
        when(imageRepo.findByVisitId(visitId)).thenReturn(Optional.empty());
        when(assessmentRepo.findByVisitId(visitId)).thenReturn(Optional.empty());
        when(riskRepo.findByVisitId(visitId)).thenReturn(Optional.of(rc));

        var result = useCase.execute(visitId);

        assertThat(result.estado()).isEqualTo("CLASIFICADO");
        assertThat(result.riskLevel()).isEqualTo("MODERADO");
    }
}
