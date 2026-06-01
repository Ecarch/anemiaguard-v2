package com.anemiaguard.person.infrastructure.inbound.rest.dto;

import com.anemiaguard.person.domain.model.DocumentType;
import com.anemiaguard.person.domain.model.Gender;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreatePersonRequest(
        DocumentType documentType,
        @Size(min = 6, max = 20) String documentNumber,
        @NotBlank @Size(max = 100) String firstName,
        @Size(max = 100) String paternalSurname,
        @Size(max = 100) String maternalSurname,
        LocalDate dateOfBirth,
        Gender gender,
        @Size(max = 20) String phone,
        @Size(min = 2, max = 2) String countryCode,
        @Pattern(regexp = "\\d{6}") String ubigeo
) {}
