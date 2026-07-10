package com.anemiaguard.patient.api.child.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ActualizarNinoRequest(
        @Size(max = 100) String firstName,
        @Size(max = 100) String lastName,
        @Pattern(regexp = "\\d{6}") String ubigeoCodigo,
        @Size(max = 150)            String comunidad,
        @Size(max = 500)            String address,
        @Pattern(regexp = "\\d{8}") String dniNino,
        Boolean consentGiven
) {}
