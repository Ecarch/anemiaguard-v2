package com.anemaguard.patient.application.port;

import com.anemaguard.patient.domain.ia.ImagenValidacionResult;

import java.util.UUID;

public interface IaService {
    ImagenValidacionResult validarImagen(UUID visitId, String storagePath);
}
