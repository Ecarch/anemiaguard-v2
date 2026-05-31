package com.anemiaguard.patient.infrastructure.feign;

import com.anemiaguard.patient.domain.ia.ImagenValidacionResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IaServiceAdapterTest {

    @Mock IaServiceClient client;
    @InjectMocks IaServiceAdapter adapter;

    @Test
    void validarImagen_traducePythonResponseADominio() {
        UUID visitId = UUID.randomUUID();
        when(client.validarImagen(any()))
                .thenReturn(new IaImagenResponseExterno(true, 0.92, List.of()));

        ImagenValidacionResult result = adapter.validarImagen(visitId, "/path/img.jpg");

        assertThat(result.valid()).isTrue();
        assertThat(result.score()).isEqualTo(0.92);
        assertThat(result.pendiente()).isFalse();
    }

    @Test
    void fallback_retornaPendiente() {
        UUID visitId = UUID.randomUUID();
        // Call fallback directly (circuit breaker not active in unit test)
        ImagenValidacionResult result = adapter.fallbackValidar(
                visitId, "/path/img.jpg", new RuntimeException("timeout"));

        assertThat(result.pendiente()).isTrue();
        assertThat(result.valid()).isFalse();
    }
}
