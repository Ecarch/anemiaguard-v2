package com.anemiaguard.patient.domain.ia;

import com.anemiaguard.patient.domain.shared.DomainException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PallorLevelTest {

    @Test
    void normalNoEsRiesgo() {
        assertThat(new PallorLevel("normal").esRiesgo()).isFalse();
    }

    @Test
    void leveEsRiesgo() {
        assertThat(new PallorLevel("leve").esRiesgo()).isTrue();
    }

    @Test
    void moderadoEsRiesgo() {
        assertThat(new PallorLevel("moderado").esRiesgo()).isTrue();
    }

    @Test
    void severoEsRiesgo() {
        assertThat(new PallorLevel("severo").esRiesgo()).isTrue();
    }

    @Test
    void valorInvalidoLanzaException() {
        assertThatThrownBy(() -> new PallorLevel("unknown"))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("inválido");
    }

    @Test
    void riskLevelAltoRequiereDerivacion() {
        assertThat(RiskLevel.ALTO.requiereDerivacion()).isTrue();
    }

    @Test
    void riskLevelBajoNoRequiereDerivacion() {
        assertThat(RiskLevel.BAJO.requiereDerivacion()).isFalse();
    }

    @Test
    void riskLevelModeradoNoRequiereDerivacion() {
        assertThat(RiskLevel.MODERADO.requiereDerivacion()).isFalse();
    }
}
