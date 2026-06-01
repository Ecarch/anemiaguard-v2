package com.anemiaguard.auth.infrastructure.inbound.rest.dto;

import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @Size(min = 2, max = 100) String name,
        @Size(max = 500) String avatarUrl
) {}
