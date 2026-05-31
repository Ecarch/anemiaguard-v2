package com.anemiaguard.patient.application.child;

import com.anemiaguard.patient.api.child.dto.EmpadronamientoRequest;
import com.anemiaguard.patient.api.child.dto.GuardianDTO;
import com.anemiaguard.patient.domain.child.Child;
import com.anemiaguard.patient.domain.child.Guardian;
import com.anemiaguard.patient.domain.child.Sex;
import com.anemiaguard.patient.domain.child.event.ChildEnrolledEvent;
import com.anemiaguard.patient.infrastructure.persistence.child.ChildRepository;
import com.anemiaguard.patient.infrastructure.persistence.child.GuardianRepository;
import com.anemiaguard.patient.infrastructure.persistence.child.HouseholdDataRepository;
import com.anemiaguard.patient.shared.mapper.ChildMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmpadronarNinoUseCaseTest {

    @Mock ChildRepository childRepo;
    @Mock GuardianRepository guardianRepo;
    @Mock HouseholdDataRepository householdRepo;
    @Mock ApplicationEventPublisher events;
    @Mock ChildMapper mapper;

    @InjectMocks EmpadronarNinoUseCase useCase;

    @Test
    void execute_guardaNino_yPublicaEvento() {
        var promotorId = UUID.randomUUID();
        var req = new EmpadronamientoRequest(
                "Juan", "Pérez",
                LocalDate.now().minusDays(400), Sex.M,
                "zona1", "Lima", true, List.of(), null
        );
        when(childRepo.save(any(Child.class))).thenAnswer(i -> i.getArgument(0));

        useCase.execute(req, promotorId);

        verify(childRepo).save(any(Child.class));
        var captor = ArgumentCaptor.forClass(ChildEnrolledEvent.class);
        verify(events).publishEvent(captor.capture());
        assertThat(captor.getValue().promotorId()).isEqualTo(promotorId);
    }

    @Test
    void execute_conGuardian_guardaGuardian() {
        var promotorId = UUID.randomUUID();
        var guardian = new GuardianDTO("María López", "madre", "999111222", "primaria");
        var req = new EmpadronamientoRequest(
                "Ana", "García",
                LocalDate.now().minusDays(500), Sex.F,
                "zona2", "Callao", true, List.of(guardian), null
        );
        when(childRepo.save(any(Child.class))).thenAnswer(i -> i.getArgument(0));

        useCase.execute(req, promotorId);

        verify(guardianRepo).save(any(Guardian.class));
    }
}
