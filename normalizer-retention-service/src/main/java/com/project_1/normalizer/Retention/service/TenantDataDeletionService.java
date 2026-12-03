package com.project_1.normalizer.Retention.service;

import com.project_1.normalizer.Retention.Repository.RetensionMessageRepository;
import com.project_1.normalizer.Retention.Repository.RetentionAuditLogRepository;
import com.project_1.normalizer.Retention.model.RetentionAuditLog;
import com.project_1.normalizer.model.CanonicalMessage;
import com.project_1.normalizer.normaliser_exceptions.InvalidRetentionDaysException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TenantDataDeletionService implements TenantDataDeletionUseCase {

    private final RetensionMessageRepository messageRepository;
    private final RetentionAuditLogRepository auditLogRepository;

    @Value("${app.disk.path}")
    private String fileStorageDirectory;

    /** Deletes all data for a tenant (DB docs and on-disk message files) */
    @Override
    public void deleteTenantData(String tenantId) {
        List<CanonicalMessage> messages = messageRepository.findByTenantId(tenantId);
        int deletedFiles = 0;
        int failedFiles = 0;

        // Validate storage path
        if (fileStorageDirectory == null || fileStorageDirectory.isBlank()) {
            // Audit and throw: storage path misconfiguration is not recoverable here
            RetentionAuditLog audit = RetentionAuditLog.builder()
                    .tenantId(tenantId)
                    .processedAt(Instant.now())
                    .status("TENANT_DELETE_FAILED")
                    .details("Storage path is not configured: app.disk.path is blank")
                    .build();
            safeAudit(audit);
            throw new InvalidRetentionDaysException.TenantDataDeletionException(tenantId, 0, 0, "Storage path not configured");
        }
        for (CanonicalMessage msg : messages) {
            String id = msg.getMessageId();
            try {
                Path filePath = Path.of(fileStorageDirectory, id + ".json");
                if (Files.exists(filePath)) {
                    Files.delete(filePath);
                    deletedFiles++;
                } else {
                    // File missing is a soft failure, proceed but record
                    failedFiles++;
                }
            } catch (IOException e) {
                log.debug("Failed deleting disk file for message {} of tenant {}: {}", id, tenantId, e.getMessage());
                failedFiles++;
            }
        }

        long dbDeleted = messageRepository.deleteByTenantId(tenantId);
        String summary = "Tenant data deletion completed: deleted " + dbDeleted + " DB messages, deleted files=" + deletedFiles + ", failed files=" + failedFiles;
        String status = failedFiles > 0 ? "TENANT_DELETE_PARTIAL_FAILURE" : "DELETED_TENANT";
        log.info("{} at {} (tenant={})", summary, Instant.now(), tenantId);

        // Audit log for tenant-level deletion summary
        RetentionAuditLog audit = RetentionAuditLog.builder()
                .tenantId(tenantId)
                .channel(null)
                .messageId(null)
                .processedAt(Instant.now())
                .cutoffDate(null)
                .retentionDays(null)
                .status(status)
                .details(summary)
                .build();
        safeAudit(audit);

        if (failedFiles > 0) {
            throw new InvalidRetentionDaysException.TenantDataDeletionException(tenantId, dbDeleted, deletedFiles, "Some files could not be deleted; see logs");
        }
    }

    private void safeAudit(RetentionAuditLog audit) {
        try {
            auditLogRepository.save(audit);
        } catch (Exception e) {
            log.debug("Failed to write retention audit log for tenant {}: {}", audit.getTenantId(), e.getMessage());
        }
    }
}
