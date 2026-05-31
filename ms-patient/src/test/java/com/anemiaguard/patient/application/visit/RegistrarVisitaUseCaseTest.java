package com.anemiaguard.patient.application.visit;

import com.anemiaguard.patient.api.visit.dto.RegistrarVisitaRequest;
import com.anemiaguard.patient.domain.visit.Visit;
import com.anemiaguard.patient.domain.visit.VisitStatus;
import com.anemiaguard.patient.infrastructure.persistence.visit.VisitRepository;
import com.anemiaguard.patient.shared.mapper.VisitMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegistrarVisitaUseCaseTest {

    @Mock VisitRepository visitRepo;
    @Mock VisitMapper mapper;
    @InjectMocks RegistrarVisitaUseCase useCase;

    @Test
    void execute_creaVisitaConEstadoPendiente() {
        var promotorId = UUID.randomUUID();
        var req = new RegistrarVisitaRequest(UUID.randomUUID(), LocalDate.now(), null, null);
        when(visitRepo.save(any(Visit.class))).thenAnswer(i -> i.getArgument(0));

        useCase.execute(req, promotorId);

        var captor = ArgumentCaptor.forClass(Visit.class);
        verify(visitRepo).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(VisitStatus.PENDIENTE);
        assertThat(captor.getValue().getPromotorId()).isEqualTo(promotorId);
    }

    @Test
    void execute_sinFecha_usaFechaDeHoy() {
        var req = new RegistrarVisitaRequest(UUID.randomUUID(), null, null, null);
        when(visitRepo.save(any(Visit.class))).thenAnswer(i -> i.getArgument(0));

        useCase.execute(req, UUID.randomUUID());

        var captor = ArgumentCaptor.forClass(Visit.class);
        verify(visitRepo).save(captor.capture());
        assertThat(captor.getValue().getVisitDate()).isEqualTo(LocalDate.now());
    }
}
