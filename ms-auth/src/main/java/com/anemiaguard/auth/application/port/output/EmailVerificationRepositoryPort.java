package com.anemiaguard.auth.application.port.output;

import com.anemiaguard.auth.domain.model.EmailVerification;

import java.util.Optional;

public interface EmailVerificationRepositoryPort {

    EmailVerification save(EmailVerification verification);

    // Returns the most recent unverified, non-deleted token for this user
    Optional<EmailVerification> findPendingByUserId(Long userId);

    // Soft-deletes all pending tokens before issuing a new one
    void deleteByUserId(Long userId);
}
