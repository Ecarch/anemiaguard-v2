package com.anemiaguard.patient.api.image.dto;

import java.util.UUID;

public record ImagenUploadResponse(
        UUID imageId,
        boolean valid,
        double qualityScore,
        boolean analisisEncolado
) {}
