package com.Project1.IngestionAndValidation.ExceptionHandling;

public class MessageIdGenerationException extends ApplicationException {
    public MessageIdGenerationException(String message) {
        super(message, "MessageIdGenerationError");
    }

    public MessageIdGenerationException(String message, Throwable cause) {
        super(message, "MessageIdGenerationError", cause);
    }
}
