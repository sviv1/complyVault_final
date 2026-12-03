package com.project_1.normalizer.normaliser_exceptions;

import java.time.Instant;
public record ApiError(String error, String message, int status, String timestamp) {
    public ApiError(String error, String message, int status) {
        this(error, message, status, Instant.now().toString());
    }
}
