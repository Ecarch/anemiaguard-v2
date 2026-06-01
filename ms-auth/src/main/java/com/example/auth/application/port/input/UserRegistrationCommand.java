package com.example.auth.application.port.input;

public record UserRegistrationCommand(
        String email,
        String username,
        String password
) {}
