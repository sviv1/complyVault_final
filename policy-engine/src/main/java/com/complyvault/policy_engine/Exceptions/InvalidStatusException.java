package com.complyvault.policy_engine.service.Exceptions;

/** Raised when client provides a status value not in ViolationEntity.Status. */
public class InvalidStatusException extends RuntimeException {
    public InvalidStatusException(String value) {
        super("Invalid violation status: " + value);
    }
}
