package com.Project1.IngestionAndValidation.ExceptionHandling;

public class AuditEventSaveException extends ApplicationException {
    public AuditEventSaveException(String message, Throwable cause) {
        super(message, "AuditEventSaveError", cause);
    }
}
