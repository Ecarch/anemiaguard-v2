package com.anemiaguard.patient.api.visit.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.UUID;

public record RegistrarVisitaRequest(
        @NotNull UUID childId,
        LocalDate visitDate,
        String notes,
        UUID syncUuid
) {}
