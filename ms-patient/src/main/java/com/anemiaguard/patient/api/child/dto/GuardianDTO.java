package com.anemiaguard.patient.api.child.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record GuardianDTO(
        @NotBlank @Size(max = 200) String fullName,
        @Size(max = 50)  String relationship,
        @Size(max = 20)  String phone,
        @Size(max = 50)  String educationLevel,
        // V005
        @Pattern(regexp = "\\d{8}") String dni,
        @Email @Size(max = 150)     String email,
        boolean isPrimary
) {}
