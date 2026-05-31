package com.anemiaguard.patient.api.child.dto;

import com.anemiaguard.patient.domain.child.Sex;
import com.anemiaguard.patient.shared.validation.ValidBirthDate;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record EmpadronamientoRequest(
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @NotNull @ValidBirthDate LocalDate birthDate,
        @NotNull Sex sex,
        @Size(max = 100) String zone,
        @Size(max = 100) String district,
        boolean consentGiven,
        @Valid List<GuardianDTO> guardians,
        @Valid HouseholdDTO household
) {}
