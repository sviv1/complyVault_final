package com.Project1.IngestionAndValidation.services;

import com.Project1.IngestionAndValidation.Models.UniqueId;
import com.Project1.IngestionAndValidation.repository.UniqueIdRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DuplicateCheckService {

    private final UniqueIdRepository uniqueIdRepository;

    public DuplicateCheckService(UniqueIdRepository uniqueIdRepository) {
        this.uniqueIdRepository = uniqueIdRepository;
    }

    public boolean isDuplicate(String stableId, String tenantId) {
        return uniqueIdRepository.existsByStableMessageIdAndTenantId(stableId, tenantId);
    }

    public void markAsProcessed(String stableId, String tenantId, String network) {
        UniqueId uniqueId = new UniqueId(stableId, tenantId, network);
        uniqueIdRepository.save(uniqueId);
    }

    public List<UniqueId> getMessagesByTenant(String tenantId) {
        return uniqueIdRepository.findByTenantId(tenantId);
    }
}
