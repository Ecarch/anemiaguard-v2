package com.anemaguard.domain.exception;

public class InvalidCredentialsException extends DomainException {
    public InvalidCredentialsException(String message) {
        super("auth.invalid-credentials", message);
    }
}
