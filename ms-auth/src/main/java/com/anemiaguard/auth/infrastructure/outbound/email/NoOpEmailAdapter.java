package com.anemiaguard.auth.infrastructure.outbound.email;

import com.anemiaguard.auth.application.port.output.EmailPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

// Adapter sin efectos para desarrollo y tests
// Reemplazar por JavaMailAdapter en producción
@Slf4j
@Component
@Profile({"default", "dev", "test"})
public class NoOpEmailAdapter implements EmailPort {

    @Override
    public void sendEmailVerification(String toEmail, String name, String verificationCode) {
        log.info("[EMAIL-NOOP] Verification email to={} code={}", toEmail, verificationCode);
    }

    @Override
    public void sendPasswordReset(String toEmail, String name, String resetLink) {
        log.info("[EMAIL-NOOP] Password reset email to={} link={}", toEmail, resetLink);
    }

    @Override
    public void sendLoginAlert(String toEmail, String name, String ipAddress, String deviceInfo) {
        log.info("[EMAIL-NOOP] Login alert to={} ip={}", toEmail, ipAddress);
    }

    @Override
    public void sendOAuthAccountLinked(String toEmail, String name, String provider) {
        log.info("[EMAIL-NOOP] OAuth linked to={} provider={}", toEmail, provider);
    }
}
