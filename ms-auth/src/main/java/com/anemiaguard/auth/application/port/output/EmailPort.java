package com.anemiaguard.auth.application.port.output;

public interface EmailPort {

    // verificationCode is a 6-digit numeric string, not a link
    void sendEmailVerification(String toEmail, String name, String verificationCode);

    void sendPasswordReset(String toEmail, String name, String resetLink);

    void sendLoginAlert(String toEmail, String name, String ipAddress, String deviceInfo);

    void sendOAuthAccountLinked(String toEmail, String name, String provider);
}
