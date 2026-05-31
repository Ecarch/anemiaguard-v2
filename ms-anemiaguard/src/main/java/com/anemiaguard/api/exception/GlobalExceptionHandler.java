package com.anemiaguard.api.exception;

import com.anemiaguard.domain.exception.DomainException;
import com.anemiaguard.domain.exception.InvalidCredentialsException;
import com.anemiaguard.domain.exception.AccountDisabledException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(InvalidCredentialsException.class)
    public ProblemDetail handleInvalidCredentials(InvalidCredentialsException ex) {
        var pd = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, ex.getMessage());
        pd.setType(URI.create("urn:anemiaguard:" + ex.getCode()));
        pd.setProperty("requestId", MDC.get("request_id"));
        pd.setProperty("errorCode", ex.getCode());
        return pd;
    }

    @ExceptionHandler(AccountDisabledException.class)
    public ProblemDetail handleAccountDisabled(AccountDisabledException ex) {
        var pd = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, ex.getMessage());
        pd.setType(URI.create("urn:anemiaguard:" + ex.getCode()));
        pd.setProperty("requestId", MDC.get("request_id"));
        pd.setProperty("errorCode", ex.getCode());
        return pd;
    }

    @ExceptionHandler(DomainException.class)
    public ProblemDetail handleDomain(DomainException ex) {
        var pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        pd.setType(URI.create("urn:anemiaguard:" + ex.getCode()));
        pd.setProperty("requestId", MDC.get("request_id"));
        pd.setProperty("errorCode", ex.getCode());
        return pd;
    }

    @ExceptionHandler(com.anemiaguard.shared.exception.ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(com.anemiaguard.shared.exception.ResourceNotFoundException ex) {
        var pd = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        pd.setType(URI.create("urn:anemiaguard:not-found"));
        pd.setProperty("requestId", MDC.get("request_id"));
        return pd;
    }

    @ExceptionHandler(com.anemiaguard.shared.exception.UnauthorizedException.class)
    public ProblemDetail handleUnauthorized(com.anemiaguard.shared.exception.UnauthorizedException ex) {
        var pd = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, ex.getMessage());
        pd.setType(URI.create("urn:anemiaguard:unauthorized"));
        pd.setProperty("requestId", MDC.get("request_id"));
        return pd;
    }

    @ExceptionHandler(com.anemiaguard.shared.exception.ConflictException.class)
    public ProblemDetail handleConflict(com.anemiaguard.shared.exception.ConflictException ex) {
        var pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        pd.setType(URI.create("urn:anemiaguard:conflict"));
        pd.setProperty("requestId", MDC.get("request_id"));
        return pd;
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleForbidden(AccessDeniedException ex) {
        var pd = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "Access denied");
        pd.setType(URI.create("urn:anemiaguard:forbidden"));
        pd.setProperty("requestId", MDC.get("request_id"));
        return pd;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = ex.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(
                        FieldError::getField,
                        f -> f.getDefaultMessage() != null ? f.getDefaultMessage() : "invalid",
                        (a, b) -> a));
        var pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Validation failed");
        pd.setType(URI.create("urn:anemiaguard:validation-error"));
        pd.setProperty("requestId", MDC.get("request_id"));
        pd.setProperty("errors", errors);
        return pd;
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleGeneric(Exception ex) {
        log.error("Unhandled exception [requestId={}]", MDC.get("request_id"), ex);
        var pd = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error");
        pd.setType(URI.create("urn:anemiaguard:internal-error"));
        pd.setProperty("requestId", MDC.get("request_id"));
        return pd;
    }
}
