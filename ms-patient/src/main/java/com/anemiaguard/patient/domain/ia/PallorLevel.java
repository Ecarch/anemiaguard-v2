package com.anemiaguard.patient.domain.ia;

import com.anemiaguard.patient.domain.shared.DomainException;

import java.util.Set;

public record PallorLevel(String value) {

    private static final Set<String> VALID = Set.of("normal", "leve", "moderado", "severo");

    public PallorLevel {
        if (!VALID.contains(value))
            throw new DomainException("pallor.invalid", "Nivel de palidez inválido: " + value);
    }

    public boolean esRiesgo() {
        return !value.equals("normal");
    }
}
