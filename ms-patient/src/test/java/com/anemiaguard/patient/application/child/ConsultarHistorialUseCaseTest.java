package com.anemiaguard.patient.application.child;

import com.anemiaguard.patient.api.visit.dto.VisitResponse;
import com.anemiaguard.patient.domain.visit.Visit;
import com.anemiaguard.patient.domain.visit.VisitStatus;
import com.anemiaguard.patient.infrastructure.persistence.visit.VisitRepository;
import com.anemiaguard.patient.shared.mapper.VisitMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConsultarHistorialUseCaseTest {

    @Mock VisitRepository visitRepo;
    @Mock VisitMapper mapper;
    @InjectMocks ConsultarHistorialUseCase useCase;

    @Test
    void execute_retornaVisitasDelNino() {
        var childId = UUID.randomUUID();
        var promotorId = UUID.randomUUID();
        var visitId = UUID.randomUUID();
        var now = OffsetDateTime.now();

        var visit = Visit.builder()
                .id(visitId)
                .childId(childId)
                .promotorId(promotorId)
                .visitDate(LocalDate.now())
                .status(VisitStatus.PENDIENTE)
                .weightKg(BigDecimal.valueOf(15.50))
                .heightCm(BigDecimal.valueOf(105.0))
                .notes("Revisión de rutina")
                .isSynced(false)
                .createdAt(now)
                .build();

        var response = new VisitResponse(
                visitId,
                childId,
                promotorId,
                LocalDate.now(),
                "PENDIENTE",
                BigDecimal.valueOf(15.50),
                BigDecimal.valueOf(105.0),
                "Revisión de rutina",
                false,
                now
        );

        when(visitRepo.findByChildIdOrderByVisitDateDesc(childId)).thenReturn(List.of(visit));
        when(mapper.toResponse(visit)).thenReturn(response);

        var result = useCase.execute(childId);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).childId()).isEqualTo(childId);
        assertThat(result.get(0).promotorId()).isEqualTo(promotorId);
        assertThat(result.get(0).status()).isEqualTo("PENDIENTE");
        verify(visitRepo).findByChildIdOrderByVisitDateDesc(childId);
        verify(mapper).toResponse(visit);
    }

    @Test
    void execute_sinVisitas_retornaListaVacia() {
        var childId = UUID.randomUUID();
        when(visitRepo.findByChildIdOrderByVisitDateDesc(childId)).thenReturn(List.of());

        var result = useCase.execute(childId);

        assertThat(result).isEmpty();
        verify(visitRepo).findByChildIdOrderByVisitDateDesc(childId);
    }

    @Test
    void execute_multiplasVisitas_ordenadasPorFecha() {
        var childId = UUID.randomUUID();
        var promotorId = UUID.randomUUID();
        var now = OffsetDateTime.now();

        var visit1 = Visit.builder()
                .id(UUID.randomUUID())
                .childId(childId)
                .promotorId(promotorId)
                .visitDate(LocalDate.now())
                .status(VisitStatus.COMPLETADO)
                .isSynced(true)
                .createdAt(now)
                .build();

        var visit2 = Visit.builder()
                .id(UUID.randomUUID())
                .childId(childId)
                .promotorId(promotorId)
                .visitDate(LocalDate.now().minusDays(5))
                .status(VisitStatus.PENDIENTE)
                .isSynced(false)
                .createdAt(now.minusDays(5))
                .build();

        var response1 = new VisitResponse(visit1.getId(), childId, promotorId,
                visit1.getVisitDate(), "COMPLETADO", null, null, null, true, now);
        var response2 = new VisitResponse(visit2.getId(), childId, promotorId,
                visit2.getVisitDate(), "PENDIENTE", null, null, null, false, now.minusDays(5));

        when(visitRepo.findByChildIdOrderByVisitDateDesc(childId))
                .thenReturn(List.of(visit1, visit2));
        when(mapper.toResponse(visit1)).thenReturn(response1);
        when(mapper.toResponse(visit2)).thenReturn(response2);

        var result = useCase.execute(childId);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).visitDate()).isAfterOrEqualTo(result.get(1).visitDate());
        verify(visitRepo).findByChildIdOrderByVisitDateDesc(childId);
    }

    @Test
    void execute_visitasConEstadosDiferentes() {
        var childId = UUID.randomUUID();
        var promotorId = UUID.randomUUID();
        var now = OffsetDateTime.now();

        var visitPendiente = Visit.builder()
                .id(UUID.randomUUID())
                .childId(childId)
                .promotorId(promotorId)
                .visitDate(LocalDate.now())
                .status(VisitStatus.PENDIENTE)
                .createdAt(now)
                .build();

        var visitCompletado = Visit.builder()
                .id(UUID.randomUUID())
                .childId(childId)
                .promotorId(promotorId)
                .visitDate(LocalDate.now().minusDays(1))
                .status(VisitStatus.COMPLETADO)
                .createdAt(now.minusDays(1))
                .build();

        var responsePendiente = new VisitResponse(
                visitPendiente.getId(), childId, promotorId,
                visitPendiente.getVisitDate(), "PENDIENTE", null, null, null, false, now);
        var responseCompletado = new VisitResponse(
                visitCompletado.getId(), childId, promotorId,
                visitCompletado.getVisitDate(), "COMPLETADO", null, null, null, false, now.minusDays(1));

        when(visitRepo.findByChildIdOrderByVisitDateDesc(childId))
                .thenReturn(List.of(visitPendiente, visitCompletado));
        when(mapper.toResponse(visitPendiente)).thenReturn(responsePendiente);
        when(mapper.toResponse(visitCompletado)).thenReturn(responseCompletado);

        var result = useCase.execute(childId);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).status()).isEqualTo("PENDIENTE");
        assertThat(result.get(1).status()).isEqualTo("COMPLETADO");
    }
}
