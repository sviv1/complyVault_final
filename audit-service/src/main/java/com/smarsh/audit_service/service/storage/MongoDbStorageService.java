package com.smarsh.audit_service.service.storage;

import com.smarsh.audit_service.exception.AuditStorageException;
import com.smarsh.audit_service.model.AuditEvent;
import com.smarsh.audit_service.repository.AuditEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;

/**
 * Writes audit events to a MongoDB collection.
 */
@Component
public class MongoDbStorageService implements IAuditStorage {

    private static final Logger logger = LoggerFactory.getLogger(MongoDbStorageService.class);

    private final AuditEventRepository auditEventRepository;

    public MongoDbStorageService(AuditEventRepository auditEventRepository) {
        this.auditEventRepository = auditEventRepository;
    }



    @Override
    public void store(AuditEvent event) throws AuditStorageException {
        try {
            auditEventRepository.save(event);
            logger.debug("Stored audit event in MongoDB for tenant={}, messageId={}",
                    event.getTenantId(), event.getMessageId());
        } catch (DataAccessException e) {
            String errorMsg = String.format("Failed to persist audit event in MongoDB for tenant=%s messageId=%s",
                    event.getTenantId(), event.getMessageId());
            logger.error(errorMsg, e);
            throw new AuditStorageException(errorMsg, e);
        }
    }
}
