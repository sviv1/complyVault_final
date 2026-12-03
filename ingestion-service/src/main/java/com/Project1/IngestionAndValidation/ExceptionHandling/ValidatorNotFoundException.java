package com.Project1.IngestionAndValidation.ExceptionHandling;

public class ValidatorNotFoundException extends ApplicationException {
    public ValidatorNotFoundException(String message) {
        super(message, "ValidatorNotFound");
    }
}
