package com.anemiaguard.auth.infrastructure.inbound.rest;

import com.anemiaguard.auth.application.port.input.ManageUserUseCase;
import com.anemiaguard.auth.domain.model.OAuthAccount;
import com.anemiaguard.auth.domain.model.OAuthProvider;
import com.anemiaguard.auth.domain.model.User;
import com.anemiaguard.auth.infrastructure.inbound.rest.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final ManageUserUseCase userUseCase;

    @GetMapping("/me")
    public UserResponse getProfile(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return toUserResponse(userUseCase.findById(userId));
    }

    @PatchMapping("/me")
    public UserResponse updateProfile(@RequestBody @Valid UpdateProfileRequest req,
                                      Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return toUserResponse(userUseCase.updateProfile(userId, req.name(), req.avatarUrl(), userId));
    }

    @PostMapping("/me/change-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@RequestBody @Valid ChangePasswordRequest req, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        userUseCase.changePassword(userId, req.currentPassword(), req.newPassword(), userId);
    }

    @GetMapping("/me/linked-accounts")
    public List<LinkedAccountResponse> linkedAccounts(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return userUseCase.linkedAccounts(userId).stream()
                .map(this::toLinkedAccountResponse)
                .toList();
    }

    @DeleteMapping("/me/linked-accounts/{provider}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlinkOAuth(@PathVariable String provider, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        userUseCase.unlinkOAuthAccount(userId, OAuthProvider.from(provider), userId);
    }

    @PostMapping("/{userId}/roles/{role}")
    @PreAuthorize("hasAuthority('ROLE_MANAGE') or (hasAuthority('ROLE_ASSIGN') and !#role.equals('ROLE_ADMIN') and !#role.equals('ROLE_SUPERADMIN'))")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void assignRole(@PathVariable Long userId, @PathVariable String role,
                           Authentication auth) {
        userUseCase.assignRole(userId, role, (Long) auth.getPrincipal());
    }

    @DeleteMapping("/{userId}/roles/{role}")
    @PreAuthorize("hasAuthority('ROLE_MANAGE') or (hasAuthority('ROLE_ASSIGN') and !#role.equals('ROLE_ADMIN') and !#role.equals('ROLE_SUPERADMIN'))")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokeRole(@PathVariable Long userId, @PathVariable String role,
                           Authentication auth) {
        userUseCase.revokeRole(userId, role, (Long) auth.getPrincipal());
    }

    @PostMapping("/{userId}/suspend")
    @PreAuthorize("hasAuthority('USER_WRITE')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void suspend(@PathVariable Long userId, Authentication auth) {
        userUseCase.suspendUser(userId, (Long) auth.getPrincipal());
    }

    @PostMapping("/{userId}/activate")
    @PreAuthorize("hasAuthority('USER_WRITE')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void activate(@PathVariable Long userId, Authentication auth) {
        userUseCase.activateUser(userId, (Long) auth.getPrincipal());
    }

    private UserResponse toUserResponse(User user) {
        return new UserResponse(user.id(), user.email(), user.username(), user.name(),
                user.avatarUrl(), user.status().name(), user.emailVerified(),
                user.mfaEnabled(), user.roles());
    }

    private LinkedAccountResponse toLinkedAccountResponse(OAuthAccount account) {
        return new LinkedAccountResponse(account.id(), account.provider().name(),
                account.providerEmail(), account.providerName(), account.createdAt());
    }
}
