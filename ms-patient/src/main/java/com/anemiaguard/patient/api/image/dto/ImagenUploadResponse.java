package com.anemiaguard.patient.api.image.dto;

import java.util.List;
import java.util.UUID;

public record ImagenUploadResponse(
        UUID imageId,
        boolean valid,
        double qualityScore,
        boolean analisisEncolado,
        List<String> failedReasons
) {}
