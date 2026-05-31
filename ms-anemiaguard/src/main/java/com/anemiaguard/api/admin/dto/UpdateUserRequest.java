package com.anemiaguard.api.admin.dto;

import jakarta.validation.constraints.Size;

public record UpdateUserRequest(
        @Size(max = 200) String fullName,
        @Size(max = 20) String phone
) {}
