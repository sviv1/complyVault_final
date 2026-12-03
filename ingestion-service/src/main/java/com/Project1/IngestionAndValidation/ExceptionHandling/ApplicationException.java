package com.Project1.IngestionAndValidation.ExceptionHandling;

public abstract class ApplicationException extends RuntimeException {
    private final String errorType;

    public ApplicationException(String message, String errorType, Throwable cause) {
        super(message, cause);
        this.errorType = errorType;
    }

    public ApplicationException(String message, String errorType) {
        super(message);
        this.errorType = errorType;
    }

    public String getErrorType() {
        return errorType;
    }
}
