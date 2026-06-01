package com.anemiaguard.auth.application.port.input;

import java.time.LocalDate;

public record CompleteProfileCommand(
        String firstName,
        String paternalSurname,  // nullable
        String maternalSurname,  // nullable
        LocalDate dateOfBirth,
        String countryCode,      // ISO 3166-1 alpha-2
        String ubigeo,           // nullable, Peru 6-digit
        String phone             // nullable
) {}
