package com.project_1.normalizer.normaliser_exceptions;

/**
 * Base class for all domain-level exceptions in Normalizer.
 * Extends RuntimeException (unchecked).
 */
public class DomainException extends RuntimeException {

    public DomainException(String message) {
        super(message);
    }

    public DomainException(String message, Throwable cause) {
        super(message, cause);
    }
}
