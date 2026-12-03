package com.project_1.normalizer.Retention.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.project_1.normalizer.Retention.dto.RetentionProcessSummaryDto;

@Slf4j
@Service
@RequiredArgsConstructor
public class RetentionDeletionScheduler {

    private final RetentionEngine retentionEngine; // application service orchestrator

    /**
     * Runs every day at 02:00 AM and deletes tenants whose messages have exceeded retention.
     */
    @Scheduled(cron = "0 0 2 * * *")
    public void runScheduledRetention() {
        RetentionProcessSummaryDto summary = retentionEngine.process();
        log.info("Retention run complete: evaluated={}, deleted={}, failedTenants={}",
                summary.getTenantsEvaluated(), summary.getTenantsDeleted(), summary.getFailedTenants());
    }
}
