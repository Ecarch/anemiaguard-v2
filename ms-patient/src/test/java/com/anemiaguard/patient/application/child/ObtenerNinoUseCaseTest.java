package com.anemiaguard.patient.application.child;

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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ObtenerNinoUseCaseTest {

    @Mock ChildRepository childRepo;
    @Mock GuardianRepository guardianRepo;
    @InjectMocks ObtenerNinoUseCase useCase;

    private Child buildChild(UUID id, UUID promotorId) {
        return Child.builder()
                .id(id)
                .codigoNino("COD-001")
                .firstName("Juan").lastName("Pérez")
                .birthDate(LocalDate.now().minusYears(2))
                .sex(Sex.M)
                .ubigeoCodigo("150101")
                .comunidad("Lima Centro")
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

    private Authentication medicoAuth() {
        Authentication auth = mock(Authentication.class);
        when(auth.getAuthorities()).thenAnswer(i ->
                List.of(new SimpleGrantedAuthority("ROLE_MEDICO")));
        return auth;
    }

    @Test
    void promotor_obtieneSuPropioNino_ok() {
        UUID childId = UUID.randomUUID();
        UUID promotorId = UUID.randomUUID();
        Child child = buildChild(childId, promotorId);

        when(childRepo.findById(childId)).thenReturn(Optional.of(child));
        when(guardianRepo.findByChildId(childId)).thenReturn(List.of());

        var result = useCase.execute(childId, promotorAuth(promotorId));

        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(childId);
    }

    @Test
    void promotor_obtienNinoDeOtroPromotor_lanza404() {
        UUID childId = UUID.randomUUID();
        UUID ownerPromotorId = UUID.randomUUID();
        UUID otherPromotorId = UUID.randomUUID();
        Child child = buildChild(childId, ownerPromotorId);

        when(childRepo.findById(childId)).thenReturn(Optional.of(child));

        assertThatThrownBy(() -> useCase.execute(childId, promotorAuth(otherPromotorId)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Niño no encontrado");
    }

    @Test
    void medico_obtieneCualquierNino_ok() {
        UUID childId = UUID.randomUUID();
        Child child = buildChild(childId, UUID.randomUUID());

        when(childRepo.findById(childId)).thenReturn(Optional.of(child));
        when(guardianRepo.findByChildId(childId)).thenReturn(List.of());

        var result = useCase.execute(childId, medicoAuth());

        assertThat(result.id()).isEqualTo(childId);
    }

    @Test
    void ninoNoExiste_lanza404() {
        UUID childId = UUID.randomUUID();
        when(childRepo.findById(childId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.execute(childId, medicoAuth()))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Niño no encontrado");
    }
}
