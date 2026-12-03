package com.Project1.IngestionAndValidation.repository;

import com.Project1.IngestionAndValidation.Models.UniqueId;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UniqueIdRepository extends MongoRepository<UniqueId, String> {
    boolean existsByStableMessageIdAndTenantId(String stableMessageId, String tenantId);
    List<UniqueId> findByTenantId(String tenantId);
}
