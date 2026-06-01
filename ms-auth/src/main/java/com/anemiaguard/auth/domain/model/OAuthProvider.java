package com.anemiaguard.auth.domain.model;

public enum OAuthProvider {
    GOOGLE,
    MICROSOFT,
    GITHUB;

    public static OAuthProvider from(String value) {
        return valueOf(value.toUpperCase());
    }
}
