package com.anemiaguard.shared.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class ValidBirthDateValidator implements ConstraintValidator<ValidBirthDate, LocalDate> {

    @Override
    public boolean isValid(LocalDate date, ConstraintValidatorContext ctx) {
        if (date == null) return true; // @NotNull handles null
        long days = ChronoUnit.DAYS.between(date, LocalDate.now());
        return days >= 180 && days <= 1080;
    }
}
