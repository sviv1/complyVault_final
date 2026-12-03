package com.project_1.normalizer.Retention.service;

import com.project_1.normalizer.Retention.Repository.RetensionMessageRepository;
import com.project_1.normalizer.Retention.Repository.RetentionPolicyRepository;
import com.project_1.normalizer.Retention.model.RetentionPolicy;

import com.project_1.normalizer.normaliser_exceptions.InvalidRetentionDaysException;
import com.project_1.normalizer.normaliser_exceptions.RetentionPolicyNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class RetentionPolicyService {

    private final RetentionPolicyRepository repository;
    private final RetensionMessageRepository messageRepository;

    /** Create or update the tenant-wide retention days (channel-agnostic) */
    @Transactional
    public RetentionPolicy upsert(String tenantId, Integer retentionDays) {
        if (retentionDays == null || retentionDays < 1) {
            throw new InvalidRetentionDaysException(tenantId, retentionDays);
        }

        Optional<RetentionPolicy> existingOpt = repository.findFirstByTenantId(tenantId);
        RetentionPolicy policy = existingOpt.orElseGet(RetentionPolicy::new);
        policy.setTenantId(tenantId);
        policy.setChannel(null); // channel-agnostic, tenant-wide
        policy.setRetentionPeriodDays(retentionDays);

        RetentionPolicy saved = repository.save(policy);
        log.info("Upserted tenant-wide retention policy for tenant {}: {} days", tenantId, saved.getRetentionPeriodDays());

        // With the simplified CanonicalMessage schema (no retentionDays field),
        // propagation to messages is not required. Retention logic uses message timestamp
        // and the tenant policy directly at processing time.
        return saved;
    }

    /** Get the tenant-wide retention policy */
    public RetentionPolicy get(String tenantId) {
        return repository.findFirstByTenantId(tenantId)
                .orElseThrow(() -> new RetentionPolicyNotFoundException(tenantId));
    }

    /** Delete tenant-wide retention policy */
    @Transactional
    public void delete(String tenantId) {
        repository.findFirstByTenantId(tenantId).ifPresent(repository::delete);
        log.info("Deleted tenant-wide retention policy for tenant {}", tenantId);
    }

    // No-op: legacy propagation removed.
}
