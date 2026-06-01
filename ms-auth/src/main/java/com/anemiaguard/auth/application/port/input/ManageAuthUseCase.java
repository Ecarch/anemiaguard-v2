package com.anemiaguard.auth.application.port.input;

import com.anemiaguard.auth.domain.model.AuthTokenPair;
import com.anemiaguard.auth.domain.model.OAuthProvider;
import com.anemiaguard.auth.domain.model.User;

public interface ManageAuthUseCase {

    User register(UserRegistrationCommand command);

    AuthTokenPair login(String email, String password, String ipAddress, String deviceInfo);

    AuthTokenPair loginWithOAuth(OAuthProvider provider, String providerSub,
                                 String providerEmail, String providerName,
                                 String ipAddress, String deviceInfo);

    AuthTokenPair refresh(String refreshToken, String ipAddress);

    void logout(String refreshToken);

    void logoutAll(Long userId);

    void forgotPassword(String email);

    void resetPassword(String token, String newPassword);

    void verifyEmail(String email, String code);

    void completeProfile(Long userId, CompleteProfileCommand command);
}
