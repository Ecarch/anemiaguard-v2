package com.anemiaguard.patient.api.child.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GuardianDTO(
        @NotBlank String fullName,
        @Size(max = 50) String relationship,
        @Size(max = 20) String phone,
        @Size(max = 50) String educationLevel
) {}
