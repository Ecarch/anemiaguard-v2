package com.anemiaguard.auth;

import com.anemiaguard.auth.application.port.output.EmailPort;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration
public class TestConfig {

    @Bean
    @Primary
    public EmailPort noOpEmailPort() {
        return new EmailPort() {
            @Override
            public void sendEmailVerification(String toEmail, String name, String verificationCode) {}

            @Override
            public void sendPasswordReset(String toEmail, String name, String resetLink) {}

            @Override
            public void sendLoginAlert(String toEmail, String name, String ipAddress, String deviceInfo) {}

            @Override
            public void sendOAuthAccountLinked(String toEmail, String name, String provider) {}
        };
    }
}
