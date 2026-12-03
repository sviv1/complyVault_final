package com.project_1.normalizer.service;

import com.project_1.normalizer.model.CanonicalMessage;

public interface StorageService {
    /**
     * Persist the raw payload for the canonical message.
     * Implementations must throw domain exceptions (ProcessingException) on failure.
     */
    void store(CanonicalMessage message, String raw);
}
// Reason: callers (MessageService) depend on this interface only — DIP.