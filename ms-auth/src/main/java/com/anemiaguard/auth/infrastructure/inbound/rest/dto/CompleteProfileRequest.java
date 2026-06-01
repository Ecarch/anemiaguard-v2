package com.anemiaguard.auth.infrastructure.inbound.rest.dto;

import jakarta.validation.constraints.*;

import java.time.LocalDate;

public record CompleteProfileRequest(
        @NotBlank @Size(max = 100) String firstName,
        @Size(max = 100) String paternalSurname,
        @Size(max = 100) String maternalSurname,
        @NotNull LocalDate dateOfBirth,
        @NotBlank @Size(min = 2, max = 2) String countryCode,
        @Pattern(regexp = "\\d{6}") String ubigeo,
        @Size(max = 20) String phone
) {}
