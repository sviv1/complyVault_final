package com.Project1.IngestionAndValidation.ExceptionHandling;

public class InvalidMessageException extends ApplicationException {
    public InvalidMessageException(String message) {
        super(message, "InvalidMessage");
    }

    public InvalidMessageException(String message, String errorType) {
        super(message, errorType);
    }
}
