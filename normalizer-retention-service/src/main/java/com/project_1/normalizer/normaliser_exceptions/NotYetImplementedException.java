package com.project_1.normalizer.normaliser_exceptions;

/**
 * Thrown when a feature or method is declared but not implemented yet.
 * Helps keep track of unimplemented functionality in the domain layer.
 */
public class NotYetImplementedException extends DomainException {
    public NotYetImplementedException(String message) {
        super(message);
    }
}
