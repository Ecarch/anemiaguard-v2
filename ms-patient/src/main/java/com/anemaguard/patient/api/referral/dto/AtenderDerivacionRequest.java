package com.anemaguard.patient.api.referral.dto;

import jakarta.validation.constraints.NotBlank;

public record AtenderDerivacionRequest(
        @NotBlank String healthCenter,
        String notes
) {}
