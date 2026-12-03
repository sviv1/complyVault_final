package com.Project1.IngestionAndValidation.ExceptionHandling;

public class SchemaValidationException extends ApplicationException {
    public SchemaValidationException(String message) {
        super(message, "SchemaValidation");
    }

    public SchemaValidationException(String message, Throwable cause) {
        super(message, "SchemaValidation", cause);
    }

    public SchemaValidationException(String message, String errorType, Throwable cause) {
        super(message, errorType, cause);
    }
}
