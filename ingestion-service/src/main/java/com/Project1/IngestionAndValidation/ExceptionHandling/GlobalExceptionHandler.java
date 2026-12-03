package com.Project1.IngestionAndValidation.ExceptionHandling;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private Map<String, Object> buildBody(String status, String errorType, String message, String stableId) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", status);
        body.put("errorType", errorType);
        body.put("message", message);
        body.put("timestamp", Instant.now().toString());
        if (stableId != null) {
            body.put("stableMessageId", stableId);
        }
        return body;
    }

    @ExceptionHandler(DuplicateMessageException.class)
    public ResponseEntity<Map<String, Object>> handleDuplicateMessage(DuplicateMessageException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "rejected");
        body.put("errorType", ex.getErrorType()); // "DuplicateMessage"
        body.put("message", ex.getMessage());

        // Only DuplicateMessageException has getStableId()
        if (ex.getStableId() != null) {
            body.put("stableMessageId", ex.getStableId());
        }

        return new ResponseEntity<>(body, HttpStatus.CONFLICT);
    }


    @ExceptionHandler(InvalidMessageException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidMessage(InvalidMessageException ex) {
        log.error("❌ " + ex.getMessage());
        return new ResponseEntity<>(buildBody("error", ex.getErrorType(), ex.getMessage(), null),
                HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(SchemaValidationException.class)
    public ResponseEntity<Map<String, Object>> handleSchemaValidation(SchemaValidationException ex) {
        return new ResponseEntity<>(buildBody("error", ex.getErrorType(), ex.getMessage(), null),
                HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(ApplicationException.class)
    public ResponseEntity<Map<String, Object>> handleApplicationException(ApplicationException ex) {
        log.error("⚠️ Application error: {}", ex.getMessage(), ex);
        return new ResponseEntity<>(buildBody("error", ex.getErrorType(), ex.getMessage(), null),
                HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneral(Exception ex) {
        log.error("Unexpected error: {}", ex.getMessage(), ex);
        return new ResponseEntity<>(buildBody("error", "GeneralError",
                "Something went wrong. Please try again later.", null),
                HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
