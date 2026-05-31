package com.anemiaguard.patient.shared.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Constraint(validatedBy = ValidBirthDateValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidBirthDate {
    String message() default "La edad del niño debe estar entre 180 y 1080 días";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
