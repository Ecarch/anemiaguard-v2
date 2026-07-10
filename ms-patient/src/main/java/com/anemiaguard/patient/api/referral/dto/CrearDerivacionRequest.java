package com.anemiaguard.patient.api.referral.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CrearDerivacionRequest(
        @NotNull UUID visitId,
        @Size(max = 200) String healthCenter,
        String referralReason
) {}
