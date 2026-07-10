package com.anemiaguard.patient.application.child;

import com.anemiaguard.patient.api.child.dto.ActualizarNinoRequest;
import com.anemiaguard.patient.domain.child.Child;
import com.anemiaguard.patient.domain.child.Sex;
import com.anemiaguard.patient.infrastructure.persistence.child.ChildRepository;
import com.anemiaguard.patient.infrastructure.persistence.child.GuardianRepository;
import com.anemiaguard.patient.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ActualizarNinoUseCaseTest {

    @Mock ChildRepository childRepo;
    @Mock GuardianRepository guardianRepo;
    @InjectMocks ActualizarNinoUseCase useCase;

    private Child buildChild(UUID id, UUID promotorId) {
        return Child.builder()
                .id(id)
                .codigoNino("COD-002")
                .firstName("María").lastName("García")
                .birthDate(LocalDate.now().minusYears(3))
                .sex(Sex.F)
                .ubigeoCodigo("150101")
                .comunidad("Callao")
                .promotorId(promotorId)
                .consentGiven(true)
                .build();
    }

    private Authentication promotorAuth(UUID promotorId) {
        Authentication auth = mock(Authentication.class);
        when(auth.getAuthorities()).thenAnswer(i ->
                List.of(new SimpleGrantedAuthority("ROLE_PROMOTOR")));
        when(auth.getName()).thenReturn(promotorId.toString());
        return auth;
    }

    private Authentication adminAuth() {
        Authentication auth = mock(Authentication.class);
        when(auth.getAuthorities()).thenAnswer(i ->
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        return auth;
    }

    @Test
    void promotor_actualizaSuPropioNino_ok() {
        UUID childId = UUID.randomUUID();
        UUID promotorId = UUID.randomUUID();
        Child child = buildChild(childId, promotorId);

        when(childRepo.findById(childId)).thenReturn(Optional.of(child));
        when(childRepo.save(any())).thenAnswer(i -> i.getArgument(0));
        when(guardianRepo.findByChildId(childId)).thenReturn(List.of());

        var req = new ActualizarNinoRequest("NuevoNombre", null, null, null, null, null, null);
        var result = useCase.execute(childId, req, promotorAuth(promotorId));

        assertThat(result.firstName()).isEqualTo("NuevoNombre");
        verify(childRepo).save(any(Child.class));
    }

    @Test
    void promotor_actualizaNinoDeOtroPromotor_lanza404() {
        UUID childId = UUID.randomUUID();
        UUID ownerPromotorId = UUID.randomUUID();
        UUID otherPromotorId = UUID.randomUUID();
        Child child = buildChild(childId, ownerPromotorId);

        when(childRepo.findById(childId)).thenReturn(Optional.of(child));

        var req = new ActualizarNinoRequest("Nombre", null, null, null, null, null, null);
        assertThatThrownBy(() -> useCase.execute(childId, req, promotorAuth(otherPromotorId)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Niño no encontrado");
    }

    @Test
    void admin_actualizaCualquierNino_ok() {
        UUID childId = UUID.randomUUID();
        Child child = buildChild(childId, UUID.randomUUID());

        when(childRepo.findById(childId)).thenReturn(Optional.of(child));
        when(childRepo.save(any())).thenAnswer(i -> i.getArgument(0));
        when(guardianRepo.findByChildId(childId)).thenReturn(List.of());

        var req = new ActualizarNinoRequest(null, "NuevoApellido", null, null, null, null, null);
        var result = useCase.execute(childId, req, adminAuth());

        assertThat(result.lastName()).isEqualTo("NuevoApellido");
    }

    @Test
    void ninoNoExiste_lanza404() {
        UUID childId = UUID.randomUUID();
        when(childRepo.findById(childId)).thenReturn(Optional.empty());

        var req = new ActualizarNinoRequest(null, null, null, null, null, null, null);
        assertThatThrownBy(() -> useCase.execute(childId, req, adminAuth()))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Niño no encontrado");
    }
}
