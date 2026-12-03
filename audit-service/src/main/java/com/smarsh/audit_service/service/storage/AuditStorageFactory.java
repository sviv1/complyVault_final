package com.smarsh.audit_service.service.storage;

import org.springframework.stereotype.Component;

/**
 * Simple factory to select an IAuditStorage implementation.
 * Right now there is only FileStorageService. In future we can add DB or Cloud storage
 * and select via config property.
 */
@Component
public class AuditStorageFactory {

    private final IAuditStorage primaryStorage;

    public AuditStorageFactory(FileStorageService fileStorageService) {
        // currently the file storage is the primary implementation
        this.primaryStorage = fileStorageService;
    }

    public IAuditStorage getStorage() {
        return primaryStorage;
    }
}
