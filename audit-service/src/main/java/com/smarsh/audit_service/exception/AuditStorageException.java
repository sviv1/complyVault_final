package com.smarsh.audit_service.exception;

/**
 * Custom exception for storage layer errors.
 */
public class AuditStorageException extends RuntimeException {
    public AuditStorageException(String message) {
        super(message);
    }

    public AuditStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}