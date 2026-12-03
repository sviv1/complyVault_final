package com.smarsh.audit_service.repository;

import com.smarsh.audit_service.model.AuditEvent;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

/**
 * Spring Data MongoDB repository for AuditEvent entities.
 */
@Repository
public interface AuditEventRepository extends MongoRepository<AuditEvent, String> {
}
