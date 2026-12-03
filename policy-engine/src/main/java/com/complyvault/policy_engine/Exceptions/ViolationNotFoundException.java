package com.complyvault.policy_engine.Exceptions;

import java.util.UUID;

/** Raised when a violation ID is missing in the repository. */
public class ViolationNotFoundException extends RuntimeException {
    public ViolationNotFoundException(UUID id) {
        super("Violation not found: " + id);
    }
}
