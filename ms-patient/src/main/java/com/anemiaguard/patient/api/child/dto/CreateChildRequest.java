package com.anemiaguard.patient.api.child.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

public record CreateChildRequest(
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @NotNull LocalDate birthDate,
        @NotBlank @Pattern(regexp = "[MF]", message = "sex must be M or F") String sex,
        @Size(max = 100) String district,
        @Size(max = 100) String zone,
        @NotNull Boolean consentGiven,
        @Valid GuardianRequest guardian
) {
    public record GuardianRequest(
            @NotBlank @Size(max = 200) String fullName,
            @Size(max = 50) String relationship,
            @Size(max = 20) String phone,
            @Size(max = 50) String educationLevel
    ) {}
}
