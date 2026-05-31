package com.anemiaguard.patient.application.referral;

import com.anemiaguard.patient.api.referral.dto.AtenderDerivacionRequest;
import com.anemiaguard.patient.domain.referral.Referral;
import com.anemiaguard.patient.domain.referral.ReferralStatus;
import com.anemiaguard.patient.domain.shared.DomainException;
import com.anemiaguard.patient.infrastructure.persistence.referral.ReferralRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AtenderDerivacionUseCaseTest {

    @Mock
    ReferralRepository referralRepo;

    @InjectMocks
    AtenderDerivacionUseCase useCase;

    @Test
    void atender_cambia_estado_a_atendido() {
        var id = UUID.randomUUID();
        var referral = Referral.builder()
                .id(id).visitId(UUID.randomUUID())
                .referredById(UUID.randomUUID())
                .status(ReferralStatus.PENDIENTE).build();
        when(referralRepo.findById(id)).thenReturn(Optional.of(referral));
        when(referralRepo.save(any())).thenAnswer(i -> i.getArgument(0));

        var req = new AtenderDerivacionRequest("Hospital Nacional", null);
        var result = useCase.atender(id, req);

        assertThat(result.status()).isEqualTo(ReferralStatus.ATENDIDO);
        assertThat(result.healthCenter()).isEqualTo("Hospital Nacional");
        assertThat(result.attendedAt()).isNotNull();
        verify(referralRepo).save(referral);
    }

    @Test
    void atender_cancelada_lanza_exception() {
        var id = UUID.randomUUID();
        var referral = Referral.builder().id(id).visitId(UUID.randomUUID())
                .referredById(UUID.randomUUID())
                .status(ReferralStatus.CANCELADO).build();
        when(referralRepo.findById(id)).thenReturn(Optional.of(referral));

        assertThatThrownBy(() -> useCase.atender(id, new AtenderDerivacionRequest("H", null)))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void atender_no_encontrada_lanza_exception() {
        var id = UUID.randomUUID();
        when(referralRepo.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.atender(id, new AtenderDerivacionRequest("H", null)))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("no encontrada");
    }
}
