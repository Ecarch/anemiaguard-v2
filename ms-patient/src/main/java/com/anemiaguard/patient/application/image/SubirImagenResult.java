package com.anemiaguard.patient.application.image;

import com.anemiaguard.patient.domain.ia.ConjunctivaImage;

import java.util.List;

public record SubirImagenResult(
        ConjunctivaImage image,
        List<String> failedReasons
) {}
