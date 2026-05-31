package com.anemiaguard.api.admin.dto;

import jakarta.validation.constraints.*;

import java.util.List;

public record CreateUserRequest(
        @NotBlank @Email String email,
        @NotBlank @Size(min = 8, max = 100) String password,
        @NotBlank @Size(max = 200) String fullName,
        @Size(max = 20) String phone,
        @NotEmpty List<String> roles
) {}
