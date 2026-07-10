package com.anemiaguard.patient.api.child.dto;

import com.anemiaguard.patient.domain.child.Sex;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record ChildDTO(
        UUID id,
        String codigoNino,
        String firstName,
        String lastName,
        LocalDate birthDate,
        Sex sex,
        String ubigeoCodigo,
        String comunidad,
        String address,
        String dniNino,
        boolean consentGiven,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {}
