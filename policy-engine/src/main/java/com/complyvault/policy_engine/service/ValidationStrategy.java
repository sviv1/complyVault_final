package com.complyvault.policy_engine.service;

import com.complyvault.policy_engine.model.CanonicalMessage;
import com.complyvault.policy_engine.model.Violation;

import java.util.List;

public interface ValidationStrategy {
    /**
     * Validates a canonical message based on a specific policy or rule.
     * @param message The canonical message to validate.
     * @return A list of violations found, or an empty list if none are found.
     */
    List<Violation> validate(CanonicalMessage message);
}