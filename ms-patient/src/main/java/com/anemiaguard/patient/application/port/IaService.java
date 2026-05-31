package com.anemiaguard.patient.application.port;

import com.anemiaguard.patient.domain.ia.ImagenValidacionResult;

import java.util.UUID;

public interface IaService {
    ImagenValidacionResult validarImagen(UUID visitId, String storagePath);
}
