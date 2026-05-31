package com.anemiaguard.patient.shared.validation;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class ValidBirthDateTest {

    private Validator validator;

    @BeforeEach
    void setUp() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    record Subject(@ValidBirthDate LocalDate birthDate) {}

    @Test
    void exactamente180DiasEsValido() {
        assertThat(validator.validate(new Subject(LocalDate.now().minusDays(180)))).isEmpty();
    }

    @Test
    void exactamente1080DiasEsValido() {
        assertThat(validator.validate(new Subject(LocalDate.now().minusDays(1080)))).isEmpty();
    }

    @Test
    void menosDe180DiasEsInvalido() {
        assertThat(validator.validate(new Subject(LocalDate.now().minusDays(179)))).isNotEmpty();
    }

    @Test
    void masDe1080DiasEsInvalido() {
        assertThat(validator.validate(new Subject(LocalDate.now().minusDays(1081)))).isNotEmpty();
    }

    @Test
    void nuloPasaValidacion() {
        assertThat(validator.validate(new Subject(null))).isEmpty();
    }
}
