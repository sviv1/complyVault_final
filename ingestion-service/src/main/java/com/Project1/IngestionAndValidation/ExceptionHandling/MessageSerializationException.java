package com.Project1.IngestionAndValidation.ExceptionHandling;

public class MessageSerializationException extends ApplicationException {
    public MessageSerializationException(String message) {
        super(message, "SerializationError");
    }

    public MessageSerializationException(String message, Throwable cause) {
        super(message, "SerializationError", cause);
    }

    public MessageSerializationException(Throwable cause) {
        super("Error during message serialization", "SerializationError", cause);
    }
}
