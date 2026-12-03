package com.project_1.normalizer.Retention.service;

import com.project_1.normalizer.Retention.Repository.RetentionPolicyRepository;
import com.project_1.normalizer.Retention.Repository.RetensionMessageRepository;
import com.project_1.normalizer.Retention.dto.RetentionProcessSummaryDto;
import com.project_1.normalizer.Retention.model.RetentionPolicy;
import com.project_1.normalizer.model.CanonicalMessage;
import com.project_1.normalizer.normaliser_exceptions.InvalidRetentionDaysException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Application service that orchestrates the retention run (channel-specific + tenant-wide).
 * Scheduler and manual endpoints should delegate to this for single source of truth.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RetentionEngine {

    private final RetentionPolicyRepository retentionPolicyRepository;
    private final RetensionMessageRepository messageRepository;
    private final TenantDataDeletionUseCase deletionService;
    private final RetentionService retentionService; // existing channel-specific processing

    /** Execute retention now and return a summary. */
    public RetentionProcessSummaryDto process() {
        Instant started = Instant.now();
        int evaluated = 0;
        int deleted = 0;
        List<String> failedTenants = new ArrayList<>();

        // 1) Run channel-specific retention
        try {
            log.info("Starting channel-specific retention processing");
            retentionService.processExpiredMessages();
        } catch (RuntimeException e) {
            log.debug("Channel-specific retention run failed: {}", e.getMessage());
        }

        // 2) Tenant-wide retention & deletion
        List<RetentionPolicy> policies = retentionPolicyRepository.findAll();
        Instant now = Instant.now();
        for (RetentionPolicy policy : policies) {
            Integer retentionDays = policy.getRetentionPeriodDays();
            if (retentionDays == null || retentionDays < 1) {
                continue;
            }
            evaluated++;
            String tenantId = policy.getTenantId();
            Instant cutoff = now.minusSeconds(retentionDays * 24L * 60L * 60L);

            List<CanonicalMessage> expired = messageRepository.findByTenantIdAndTimestampBefore(tenantId, cutoff);
            if (!expired.isEmpty()) {
                log.info("Tenant {} has {} messages older than retention of {} days — deleting tenant data",
                        tenantId, expired.size(), retentionDays);
                try {
                    deletionService.deleteTenantData(tenantId);
                    deleted++;
                } catch (InvalidRetentionDaysException.TenantDataDeletionException ex) {
                    log.debug("Tenant {} deletion encountered issues: {}", tenantId, ex.getMessage());
                    failedTenants.add(tenantId);
                }
            }
        }

        return RetentionProcessSummaryDto.builder()
                .startedAt(started.toString())
                .finishedAt(Instant.now().toString())
                .tenantsEvaluated(evaluated)
                .tenantsDeleted(deleted)
                .failedTenants(failedTenants)
                .build();
    }
}
