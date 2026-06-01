package com.anemiaguard.auth.application.port.input;

public record UserRegistrationCommand(
        String email,
        String username,
        String password
) {}
