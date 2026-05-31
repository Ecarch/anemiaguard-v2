package com.anemiaguard.patient.infrastructure.feign;

import com.anemiaguard.patient.application.port.IaService;
import com.anemiaguard.patient.domain.ia.ImagenValidacionResult;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class IaServiceAdapter implements IaService {

    private final IaServiceClient client;

    @CircuitBreaker(name = "iaService", fallbackMethod = "fallbackValidar")
    @Override
    public ImagenValidacionResult validarImagen(UUID visitId, String storagePath) {
        IaImagenResponseExterno ext = client.validarImagen(
                new IaImagenRequestExterno(visitId.toString(), storagePath));
        return ImagenValidacionResult.of(
                ext.valid(),
                ext.score(),
                ext.failedReasons() != null ? ext.failedReasons() : List.of()
        );
    }

    ImagenValidacionResult fallbackValidar(UUID visitId, String storagePath, Throwable t) {
        log.warn("ia-api no disponible para visit {}: {}", visitId, t.getMessage());
        return ImagenValidacionResult.enPendiente();
    }
}
