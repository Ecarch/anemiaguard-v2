package com.anemiaguard.patient.api.child.dto;

import com.anemiaguard.patient.domain.child.Sex;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record NinoDetalleDTO(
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
        OffsetDateTime updatedAt,
        List<GuardianDetalleDTO> guardians
) {
    public record GuardianDetalleDTO(
            UUID id,
            String fullName,
            String relationship,
            String phone,
            String dni,
            String email,
            boolean isPrimary
    ) {}
}
