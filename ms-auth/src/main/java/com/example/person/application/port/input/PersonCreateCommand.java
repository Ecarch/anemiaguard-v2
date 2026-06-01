package com.example.person.application.port.input;

import com.example.person.domain.model.DocumentType;
import com.example.person.domain.model.Gender;

import java.time.LocalDate;

public record PersonCreateCommand(
        DocumentType documentType,   // nullable
        String documentNumber,       // nullable
        String firstName,
        String paternalSurname,      // nullable
        String maternalSurname,      // nullable
        LocalDate dateOfBirth,       // nullable
        Gender gender,               // nullable
        String phone,                // nullable
        String countryCode,          // nullable, ISO 3166-1 alpha-2
        String ubigeo                // nullable, Peru 6-digit
) {}
