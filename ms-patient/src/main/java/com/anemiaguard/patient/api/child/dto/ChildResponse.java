package com.anemiaguard.patient.api.child.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record ChildResponse(
        UUID id,
        String codigoNino,
        String firstName,
        String lastName,
        LocalDate birthDate,
        String sex,
        String district,
        String zone,
        UUID promotorId,
        boolean consentGiven,
        OffsetDateTime createdAt
) {}
