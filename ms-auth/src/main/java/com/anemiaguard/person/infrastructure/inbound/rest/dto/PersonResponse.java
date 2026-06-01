package com.anemiaguard.person.infrastructure.inbound.rest.dto;

import java.time.LocalDate;

public record PersonResponse(
        Long id,
        Long userId,
        String documentType,
        String documentNumber,
        String firstName,
        String paternalSurname,
        String maternalSurname,
        String fullName,
        LocalDate dateOfBirth,
        String gender,
        String phone,
        String countryCode,
        String ubigeo
) {}
