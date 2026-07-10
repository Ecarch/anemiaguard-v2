package com.anemiaguard.patient.application.visit;

import com.anemiaguard.patient.api.visit.dto.CompletarVisitaRequest;
import com.anemiaguard.patient.domain.shared.DomainException;
import com.anemiaguard.patient.domain.visit.Visit;
import com.anemiaguard.patient.domain.visit.VisitStatus;
import com.anemiaguard.patient.infrastructure.persistence.outbox.OutboxEvent;
import com.anemiaguard.patient.infrastructure.persistence.outbox.OutboxRepository;
import com.anemiaguard.patient.infrastructure.persistence.visit.VisitRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import jakarta.persistence.OptimisticLockException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CompletarVisitaUseCaseTest {

    @Mock VisitRepository visitRepo;
    @Mock OutboxRepository outboxRepo;
    @InjectMocks CompletarVisitaUseCase useCase;

    @Test
    void execute_actualizaPesoTallaYCambiaEstado() {
        var visitId = UUID.randomUUID();
        var visit = Visit.builder()
                .id(visitId).childId(UUID.randomUUID())
                .promotorId(UUID.randomUUID())
                .visitDate(LocalDate.now())
                .status(VisitStatus.PENDIENTE).build();
        when(visitRepo.findById(visitId)).thenReturn(Optional.of(visit));
        when(visitRepo.save(any())).thenAnswer(i -> i.getArgument(0));

        var req = new CompletarVisitaRequest(new BigDecimal("12.5"), new BigDecimal("85.0"), null);
        useCase.execute(visitId, req);

        assertThat(visit.getStatus()).isEqualTo(VisitStatus.PENDIENTE_IA);
        assertThat(visit.getWeightKg()).isEqualByComparingTo("12.5");
        verify(outboxRepo).save(any(OutboxEvent.class));
    }

    @Test
    void execute_visitaNoExiste_lanzaException() {
        var visitId = UUID.randomUUID();
        when(visitRepo.findById(visitId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.execute(visitId,
                new CompletarVisitaRequest(new BigDecimal("10.0"), new BigDecimal("80.0"), null)))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("Visita no encontrada");
    }

    @Test
    void execute_visitaNoEnPendiente_lanzaException() {
        var visitId = UUID.randomUUID();
        var visit = Visit.builder().id(visitId).childId(UUID.randomUUID())
                .promotorId(UUID.randomUUID()).visitDate(LocalDate.now())
                .status(VisitStatus.COMPLETADO).build();
        when(visitRepo.findById(visitId)).thenReturn(Optional.of(visit));

        assertThatThrownBy(() -> useCase.execute(visitId,
                new CompletarVisitaRequest(new BigDecimal("10.0"), new BigDecimal("80.0"), null)))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("PENDIENTE");
    }

    @Test
    void execute_concurrentUpdate_optimisticLockPropagates() {
        var visitId = UUID.randomUUID();
        var visit = Visit.builder().id(visitId).childId(UUID.randomUUID())
                .promotorId(UUID.randomUUID()).visitDate(LocalDate.now())
                .status(VisitStatus.PENDIENTE).build();
        when(visitRepo.findById(visitId)).thenReturn(Optional.of(visit));
        when(visitRepo.save(any())).thenThrow(new OptimisticLockException("Concurrent update detected"));

        assertThatThrownBy(() -> useCase.execute(visitId,
                new CompletarVisitaRequest(new BigDecimal("11.0"), new BigDecimal("82.0"), null)))
                .isInstanceOf(OptimisticLockException.class);
    }
}
