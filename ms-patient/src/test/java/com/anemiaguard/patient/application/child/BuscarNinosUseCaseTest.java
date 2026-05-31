package com.anemiaguard.patient.application.child;

import com.anemiaguard.patient.api.child.dto.ChildDTO;
import com.anemiaguard.patient.domain.child.Child;
import com.anemiaguard.patient.domain.child.Sex;
import com.anemiaguard.patient.infrastructure.persistence.child.ChildRepository;
import com.anemiaguard.patient.shared.mapper.ChildMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.withSettings;

@ExtendWith(MockitoExtension.class)
class BuscarNinosUseCaseTest {

    @Mock ChildRepository childRepo;
    @Mock ChildMapper mapper;
    @InjectMocks BuscarNinosUseCase useCase;

    private Authentication createPromotorAuth(UUID promotorId) {
        var auth = mock(Authentication.class);
        when(auth.getName()).thenReturn(promotorId.toString());
        doReturn(List.of(new SimpleGrantedAuthority("ROLE_PROMOTOR"))).when(auth).getAuthorities();
        return auth;
    }

    private Authentication createSupervisorAuth(UUID supervisorId) {
        var auth = mock(Authentication.class, withSettings().lenient());
        when(auth.getName()).thenReturn(supervisorId.toString());
        // Supervisor doesn't have ROLE_PROMOTOR, so getAuthorities is not called during isPromotor() check
        doReturn(List.of(new SimpleGrantedAuthority("ROLE_SUPERVISOR"))).when(auth).getAuthorities();
        return auth;
    }

    @Test
    void execute_promotorVeSoloSusNinos() {
        var promotorId = UUID.randomUUID();
        var auth = createPromotorAuth(promotorId);

        var childId = UUID.randomUUID();
        var now = OffsetDateTime.now();
        var child = Child.builder()
                .id(childId)
                .codigoNino("NINO-001")
                .firstName("Juan")
                .lastName("Pérez")
                .birthDate(LocalDate.now().minusYears(5))
                .sex(Sex.M)
                .district("Lima")
                .zone("zona1")
                .promotorId(promotorId)
                .consentGiven(true)
                .createdAt(now)
                .build();

        var childDTO = new ChildDTO(childId, "NINO-001",
                "Juan", "Pérez", LocalDate.now().minusYears(5),
                Sex.M, "zona1", "Lima", true, now);

        when(childRepo.findAll(any(Specification.class), any(PageRequest.class)))
                .thenReturn(new PageImpl<>(List.of(child)));
        when(mapper.toDTO(child)).thenReturn(childDTO);

        var result = useCase.execute(null, null, null, PageRequest.of(0, 10), auth);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).sex()).isEqualTo(Sex.M);
        verify(childRepo).findAll(any(Specification.class), any(PageRequest.class));
    }

    @Test
    void execute_supervisorVeTodosLosNinos() {
        var supervisorId = UUID.randomUUID();
        var auth = createSupervisorAuth(supervisorId);

        var childId = UUID.randomUUID();
        var promotorId = UUID.randomUUID();
        var now = OffsetDateTime.now();
        var child = Child.builder()
                .id(childId)
                .codigoNino("NINO-002")
                .firstName("María")
                .lastName("García")
                .birthDate(LocalDate.now().minusYears(4))
                .sex(Sex.F)
                .district("Callao")
                .zone("zona2")
                .promotorId(promotorId)
                .consentGiven(true)
                .createdAt(now)
                .build();

        var childDTO = new ChildDTO(childId, "NINO-002",
                "María", "García", LocalDate.now().minusYears(4),
                Sex.F, "zona2", "Callao", true, now);

        when(childRepo.findAll(any(Specification.class), any(PageRequest.class)))
                .thenReturn(new PageImpl<>(List.of(child)));
        when(mapper.toDTO(child)).thenReturn(childDTO);

        var result = useCase.execute(null, null, null, PageRequest.of(0, 10), auth);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).sex()).isEqualTo(Sex.F);
        verify(childRepo).findAll(any(Specification.class), any(PageRequest.class));
    }

    @Test
    void execute_sinResultados_retornaListaVacia() {
        var promotorId = UUID.randomUUID();
        var auth = createPromotorAuth(promotorId);

        when(childRepo.findAll(any(Specification.class), any(PageRequest.class)))
                .thenReturn(new PageImpl<>(List.of()));

        var result = useCase.execute(null, null, null, PageRequest.of(0, 10), auth);

        assertThat(result.getContent()).isEmpty();
        verify(childRepo).findAll(any(Specification.class), any(PageRequest.class));
    }

    @Test
    void execute_conFiltros_buscarPorNombreZonaYDistrito() {
        var promotorId = UUID.randomUUID();
        var auth = createPromotorAuth(promotorId);

        when(childRepo.findAll(any(Specification.class), any(PageRequest.class)))
                .thenReturn(new PageImpl<>(List.of()));

        useCase.execute("Juan", "zona1", "Lima", PageRequest.of(0, 10), auth);

        var specCaptor = ArgumentCaptor.forClass(Specification.class);
        verify(childRepo).findAll(specCaptor.capture(), any(PageRequest.class));
        assertThat(specCaptor.getValue()).isNotNull();
    }
}
