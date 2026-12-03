package com.smarsh.audit_service.service.storage;

import com.smarsh.audit_service.model.AuditEvent;
import com.smarsh.audit_service.exception.AuditStorageException;

/**
 * Abstraction for audit storage backends (file, DB, cloud).
 */
public interface IAuditStorage {
    /**
     * Persist audit event (append).
     *
     * @param event AuditEvent to persist
     * @throws AuditStorageException on storage error
     */
    void store(AuditEvent event) throws AuditStorageException;
}
