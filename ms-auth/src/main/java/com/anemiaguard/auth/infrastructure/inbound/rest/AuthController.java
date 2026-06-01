package com.anemiaguard.auth.infrastructure.inbound.rest;

import com.anemiaguard.auth.application.port.input.CompleteProfileCommand;
import com.anemiaguard.auth.application.port.input.ManageAuthUseCase;
import com.anemiaguard.auth.application.port.input.UserRegistrationCommand;
import com.anemiaguard.auth.domain.model.AuthTokenPair;
import com.anemiaguard.auth.domain.model.User;
import com.anemiaguard.auth.infrastructure.inbound.rest.dto.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final ManageAuthUseCase authUseCase;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@RequestBody @Valid RegisterRequest req) {
        UserRegistrationCommand cmd = new UserRegistrationCommand(
                req.email(), req.username(), req.password());
        return toUserResponse(authUseCase.register(cmd));
    }

    @PostMapping("/complete-profile")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void completeProfile(@RequestBody @Valid CompleteProfileRequest req,
                                Authentication auth) {
        authUseCase.completeProfile((Long) auth.getPrincipal(), toCompleteProfileCommand(req));
    }

    @PostMapping("/login")
    public AuthResponse login(@RequestBody @Valid LoginRequest req, HttpServletRequest request) {
        AuthTokenPair tokens = authUseCase.login(
                req.email(), req.password(),
                request.getRemoteAddr(), request.getHeader("User-Agent"));
        return toAuthResponse(tokens);
    }

    @PostMapping("/refresh")
    public AuthResponse refresh(@RequestBody @Valid RefreshTokenRequest req,
                                HttpServletRequest request) {
        AuthTokenPair tokens = authUseCase.refresh(req.refreshToken(), request.getRemoteAddr());
        return toAuthResponse(tokens);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@RequestBody @Valid RefreshTokenRequest req) {
        authUseCase.logout(req.refreshToken());
    }

    @PostMapping("/logout-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logoutAll(Authentication auth) {
        authUseCase.logoutAll((Long) auth.getPrincipal());
    }

    @PostMapping("/forgot-password")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void forgotPassword(@RequestBody @Valid ForgotPasswordRequest req) {
        authUseCase.forgotPassword(req.email());
    }

    @PostMapping("/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@RequestBody @Valid ResetPasswordRequest req) {
        authUseCase.resetPassword(req.token(), req.newPassword());
    }

    @PostMapping("/verify-email")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void verifyEmail(@RequestBody @Valid VerifyEmailRequest req) {
        authUseCase.verifyEmail(req.email(), req.code());
    }

    @GetMapping("/oauth2/failure")
    public ResponseEntity<Map<String, String>> oauthFailure() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", "oauth_authentication_failed"));
    }

    private AuthResponse toAuthResponse(AuthTokenPair tokens) {
        return new AuthResponse(tokens.accessToken(), tokens.refreshToken(),
                tokens.accessTokenExpiresIn(), tokens.tokenType());
    }

    private UserResponse toUserResponse(User user) {
        return new UserResponse(user.id(), user.email(), user.username(), user.name(),
                user.avatarUrl(), user.status().name(), user.emailVerified(),
                user.mfaEnabled(), user.roles());
    }

    private CompleteProfileCommand toCompleteProfileCommand(CompleteProfileRequest req) {
        return new CompleteProfileCommand(
                req.firstName(), req.paternalSurname(), req.maternalSurname(),
                req.dateOfBirth(), req.countryCode(), req.ubigeo(), req.phone());
    }
}
