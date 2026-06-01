package com.anemiaguard.auth.infrastructure.inbound.rest;

import com.anemiaguard.auth.application.port.output.ApiErrorRepositoryPort;
import com.anemiaguard.auth.domain.model.ApiErrorEvent;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final ApiErrorRepositoryPort apiErrorRepository;

    record ErrorResponse(int status, String error, Object details) {}

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ErrorResponse> handleResponseStatus(ResponseStatusException ex,
                                                        HttpServletRequest request) {
        int status = ex.getStatusCode().value();
        // Log to DB: skip 400 (validation noise) and 401 (expected auth failures)
        if (status != 400 && status != 401) {
            persistError(request, status, ex.getReason(), null);
        }
        return ResponseEntity.status(ex.getStatusCode())
                .body(new ErrorResponse(status, ex.getReason(), null));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        List<Map<String, String>> errors = ex.getBindingResult().getFieldErrors().stream()
                .map((FieldError e) -> Map.of("field", e.getField(), "message", e.getDefaultMessage()))
                .toList();
        return ResponseEntity.badRequest()
                .body(new ErrorResponse(400, "validation_failed", errors));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErrorResponse> handleGeneric(Exception ex, HttpServletRequest request) {
        log.error("Unhandled exception on {} {}: {}", request.getMethod(),
                request.getRequestURI(), ex.getMessage(), ex);
        persistError(request, 500, "internal_server_error", ex.getMessage());
        return ResponseEntity.internalServerError()
                .body(new ErrorResponse(500, "internal_server_error", null));
    }

    private void persistError(HttpServletRequest request, int status,
                               String errorCode, String message) {
        try {
            ApiErrorEvent event = new ApiErrorEvent(
                    null, extractUserId(),
                    request.getRequestURI(), request.getMethod(),
                    status, errorCode, message,
                    request.getRemoteAddr(), OffsetDateTime.now());
            apiErrorRepository.save(event);
        } catch (Exception e) {
            log.warn("Failed to persist API error event: {}", e.getMessage());
        }
    }

    private Long extractUserId() {
        try {
            var auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getPrincipal() instanceof Long id) {
                return id;
            }
        } catch (Exception ignored) {
        }
        return null;
    }
}
