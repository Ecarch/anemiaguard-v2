package com.anemiaguard.auth.domain.model;

public enum UserStatus {
    PENDING_VERIFICATION,  // registered, email not yet verified
    PENDING_PROFILE,       // email verified, profile not complete (OAuth users)
    PENDING_APPROVAL,      // profile complete, awaiting admin approval
    ACTIVE,                // fully active, approved account
    SUSPENDED,             // blocked by admin
    DELETED                // soft deleted
}
