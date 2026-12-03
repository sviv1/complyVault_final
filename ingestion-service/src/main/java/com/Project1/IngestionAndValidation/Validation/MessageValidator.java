
package com.Project1.IngestionAndValidation.Validation;

import com.Project1.IngestionAndValidation.ExceptionHandling.SchemaValidationException;

public interface MessageValidator {
    /**
     * Validate the incoming JSON payload.
     *
     * @param payload JSON payload to validate
     * @throws SchemaValidationException if the payload fails schema validation
     */
    void validate(String payload) throws SchemaValidationException;

    /**
     * Returns the network type this validator supports (e.g., "slack", "email").
     */
    String getNetwork();  // e.g. "slack", "email", "whatsapp"
}
