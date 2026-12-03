package com.project_1.normalizer.normaliser_exceptions;


import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ApiError> onValidation(ValidationException ex) {
        return build(HttpStatus.BAD_REQUEST, "ValidationError", ex.getMessage());
    }

    @ExceptionHandler(JsonParseException.class)
    public ResponseEntity<ApiError> onJson(JsonParseException ex) {
        return build(HttpStatus.UNPROCESSABLE_ENTITY, "JsonParseError", ex.getMessage());
    }

    @ExceptionHandler(ProcessingException.class)
    public ResponseEntity<ApiError> onProcessing(ProcessingException ex) {
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "ProcessingError", ex.getMessage());
    }

    @ExceptionHandler(DomainException.class)
    public ResponseEntity<ApiError> onDomain(DomainException ex) {
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "DomainError", ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> onOther(Exception ex) {
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "UnexpectedError", ex.getMessage());
    }

    // Handle "not yet implemented" features
    @ExceptionHandler(NotYetImplementedException.class)
    public ResponseEntity<ApiError> handleNotYet(NotYetImplementedException ex) {
        return ResponseEntity
                .status(HttpStatus.NOT_IMPLEMENTED) // 501
                .body(new ApiError(
                        "NotYetImplemented",
                        ex.getMessage(),
                        HttpStatus.NOT_IMPLEMENTED.value(),
                        Instant.now().toString()
                ));
    }

    // ===== Retention-specific exceptions consolidated here =====
    @ExceptionHandler(InvalidRetentionDaysException.class)
    public ResponseEntity<ApiError> onInvalidRetentionDays(InvalidRetentionDaysException ex) {
        return build(HttpStatus.BAD_REQUEST, "InvalidRetentionDays", ex.getMessage());
    }

    @ExceptionHandler(RetentionPolicyNotFoundException.class)
    public ResponseEntity<ApiError> onRetentionPolicyNotFound(RetentionPolicyNotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, "RetentionPolicyNotFound", ex.getMessage());
    }

    @ExceptionHandler(com.project_1.normalizer.normaliser_exceptions.InvalidRetentionDaysException.TenantDataDeletionException.class)
    public ResponseEntity<ApiError> onTenantDataDeletion(com.project_1.normalizer.normaliser_exceptions.InvalidRetentionDaysException.TenantDataDeletionException ex) {
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "TenantDataDeletionError", ex.getMessage());
    }

    // Bind validation errors (e.g., @Valid failures)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> onMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult()
                .getAllErrors()
                .stream()
                .findFirst()
                .map(err -> err.getDefaultMessage())
                .orElse("Validation failed");
        return build(HttpStatus.BAD_REQUEST, "ValidationError", message);
    }

    private ResponseEntity<ApiError> build(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status)
                .body(new ApiError(code, message, status.value()));
    }
}
