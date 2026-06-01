package com.anemiaguard.auth.infrastructure.inbound.rest;

import com.anemiaguard.auth.application.port.input.QueryLoginHistoryUseCase;
import com.anemiaguard.auth.application.port.output.ApiErrorRepositoryPort;
import com.anemiaguard.auth.application.port.output.LoginSessionRepositoryPort;
import com.anemiaguard.auth.domain.model.ApiErrorEvent;
import com.anemiaguard.auth.domain.model.LoginSession;
import com.anemiaguard.auth.infrastructure.inbound.rest.dto.ApiErrorResponse;
import com.anemiaguard.auth.infrastructure.inbound.rest.dto.LoginHistoryResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class LoginHistoryController {

    private final QueryLoginHistoryUseCase loginHistoryUseCase;
    private final LoginSessionRepositoryPort loginSessionRepository;
    private final ApiErrorRepositoryPort apiErrorRepository;

    // ─── User: own login history ──────────────────────────────────────────────

    @GetMapping("/api/v1/users/me/login-history")
    public List<LoginHistoryResponse> getMyHistory(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            Authentication auth) {
        return loginHistoryUseCase.getLoginHistory((Long) auth.getPrincipal(), from, to)
                .stream().map(this::toLoginResponse).toList();
    }

    @GetMapping("/api/v1/users/me/login-history/last")
    public ResponseEntity<LoginHistoryResponse> getLastLogin(Authentication auth) {
        return loginHistoryUseCase.getLastLogin((Long) auth.getPrincipal())
                .map(this::toLoginResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // ─── Admin: all login sessions + API error log ─────────────────────────────

    @GetMapping("/api/v1/admin/login-sessions")
    @PreAuthorize("hasAuthority('AUDIT_READ')")
    public List<LoginHistoryResponse> getAllSessions(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            @RequestParam(required = false) Long userId) {
        List<LoginSession> sessions = userId != null
                ? loginHistoryUseCase.getLoginHistory(userId, from, to)
                : loginSessionRepository.findAllBetween(from, to);
        return sessions.stream().map(this::toLoginResponse).toList();
    }

    @GetMapping("/api/v1/admin/api-errors")
    @PreAuthorize("hasAuthority('AUDIT_READ')")
    public List<ApiErrorResponse> getApiErrors(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            @RequestParam(required = false) Integer statusCode) {
        List<ApiErrorEvent> events = statusCode != null
                ? apiErrorRepository.findByStatusCodeAndBetween(statusCode, from, to)
                : apiErrorRepository.findBetween(from, to);
        return events.stream().map(this::toErrorResponse).toList();
    }

    private LoginHistoryResponse toLoginResponse(LoginSession s) {
        return new LoginHistoryResponse(s.id(), s.ipAddress(), s.deviceInfo(), s.occurredAt());
    }

    private ApiErrorResponse toErrorResponse(ApiErrorEvent e) {
        return new ApiErrorResponse(e.id(), e.userId(), e.path(), e.method(),
                e.statusCode(), e.errorCode(), e.message(), e.ipAddress(), e.occurredAt());
    }
}
