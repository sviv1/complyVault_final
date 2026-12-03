package com.Project1.Search.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
public class SearchExecutionException extends RuntimeException {
    public SearchExecutionException(String message) {
        super(message);
    }

    public SearchExecutionException(String message, Throwable cause) {
        super(message, cause);
    }
}
