package com.anemiaguard.auth.infrastructure.inbound.rest.dto;

import jakarta.validation.constraints.*;

public record RegisterRequest(
        @NotBlank @Email String email,
        @NotBlank @Pattern(regexp = "[a-zA-Z0-9_]{3,30}",
                message = "Username must be 3-30 characters: letters, digits, or underscore")
        String username,
        @NotBlank @Size(min = 8, max = 128) String password
) {}
