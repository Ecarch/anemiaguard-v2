package com.anemiaguard.domain.exception;

public class AccountDisabledException extends DomainException {
    public AccountDisabledException(String message) {
        super("auth.account-disabled", message);
    }
}
