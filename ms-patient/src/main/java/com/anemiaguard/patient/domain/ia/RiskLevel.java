package com.anemiaguard.patient.domain.ia;

public enum RiskLevel {
    BAJO, MODERADO, ALTO;

    public boolean requiereDerivacion() {
        return this == ALTO;
    }
}
