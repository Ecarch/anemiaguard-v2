package com.anemiaguard.patient.api.child.dto;

import jakarta.validation.constraints.Min;

public record HouseholdDTO(
        Boolean hasSafeWater,
        Boolean hasSanitation,
        String housingType,
        @Min(1) Short familySize
) {}
