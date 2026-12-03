package com.Project1.IngestionAndValidation.Validation;

import com.Project1.IngestionAndValidation.ExceptionHandling.SchemaValidationException;
import org.everit.json.schema.Schema;
import org.everit.json.schema.ValidationException;
import org.everit.json.schema.loader.SchemaLoader;
import org.json.JSONObject;
import org.json.JSONTokener;

import java.util.LinkedHashSet;
import java.util.Set;

public abstract class AbstractJsonSchemaValidator implements MessageValidator {

    private final Schema schema;

    public AbstractJsonSchemaValidator(String schemaPath) {
        JSONObject schemaJson = new JSONObject(
                new JSONTokener(this.getClass().getResourceAsStream(schemaPath))
        );
        this.schema = SchemaLoader.load(schemaJson);
    }

    @Override
    public void validate(String payload) throws SchemaValidationException {
        try {
            JSONObject input = new JSONObject(payload);
            schema.validate(input); // may throw ValidationException
        } catch (ValidationException validationEx) {
            Set<String> missingFields = new LinkedHashSet<>();
            collectMissingFields(validationEx, missingFields);

            String errorType;
            String customMessage;

            if (!missingFields.isEmpty()) {
                errorType = "fieldMissing";
                customMessage = "Missing required fields: " + String.join(", ", missingFields);
            } else {
                errorType = "invalidFormat";
                customMessage = cleanValidationMessage(validationEx.getMessage());
            }

            throw new SchemaValidationException(customMessage, errorType, validationEx);
        } catch (Exception e) {
            throw new SchemaValidationException("Invalid JSON payload: " + e.getMessage(), "invalidJson", e);
        }
    }

    private void collectMissingFields(ValidationException ex, Set<String> missingFields) {
        if (ex == null) return;

        String msg = ex.getMessage();
        if (msg != null && msg.contains("required key")) {
            String field = extractField(msg);
            if (field != null && !field.isEmpty()) missingFields.add(field);
        }

        for (ValidationException cause : ex.getCausingExceptions()) {
            collectMissingFields(cause, missingFields);
        }
    }

    private String extractField(String msg) {
        if (msg == null) return null;
        int start = msg.indexOf('[');
        int end = msg.indexOf(']');
        if (start != -1 && end != -1 && end > start) {
            return msg.substring(start + 1, end);
        }
        return msg;
    }

    private String cleanValidationMessage(String raw) {
        return raw == null ? "Schema validation failed" : raw;
    }
}
