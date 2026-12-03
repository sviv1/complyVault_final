package com.smarsh.audit_service.service;

import com.smarsh.audit_service.dto.AuditEventDTO;
import com.smarsh.audit_service.model.AuditEvent;
import com.smarsh.audit_service.service.storage.IAuditStorage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class AuditService {

    private static final Logger logger = LoggerFactory.getLogger(AuditService.class);
    private final List<IAuditStorage> storageServices;

    public AuditService(List<IAuditStorage> storageServices) {
        this.storageServices = storageServices;
    }

    public void record(AuditEventDTO dto) {
        try {
            // Set tenant context in MDC for logging
            MDC.put("tenantId", dto.getTenantId());

            // Enhanced logging based on event type
            logSpecificEventType(dto);

            // Convert DTO to model with timestamp
            Instant timestamp = dto.getTimestamp() != null ? dto.getTimestamp() : Instant.now();

            AuditEvent auditEvent = new AuditEvent(
                    dto.getServiceName(),
                    dto.getMessageId(),
                    dto.getEventType(),
                    dto.getTenantId(),
                    dto.getEndpoint(),
                    dto.getStatus(),
                    dto.getDetails(),
                    timestamp
            );

            // Store in all configured storage services
            for (IAuditStorage storage : storageServices) {
                storage.store(auditEvent);
            }

            // Log successful storage
            logger.info("Audit event stored: {} - Status: {} for tenant: {}, messageId: {}",
                    dto.getEventType(), dto.getStatus(), dto.getTenantId(), dto.getMessageId());

        } catch (Exception e) {
            logger.error("Failed to record audit event: {} for tenant: {}, messageId: {} - Error: {}",
                    dto.getEventType(), dto.getTenantId(), dto.getMessageId(), e.getMessage(), e);
            throw e;
        } finally {
            // Clean up MDC
            MDC.clear();
        }
    }

    /**
     * Log specific details based on event type
     */
    private void logSpecificEventType(AuditEventDTO dto) {
        String eventType = dto.getEventType();
        String tenant = dto.getTenantId();
        String messageId = dto.getMessageId();
        String status = dto.getStatus();

        switch (eventType) {
            case "MESSAGE_RECEIVED":
                logger.info("MESSAGE_RECEIVED: New message from tenant: {} | MessageId: {} | Status: {}",
                        tenant, messageId, status);
                break;

            case "DUPLICATE_MESSAGE":
                logger.warn("DUPLICATE_MESSAGE: Duplicate detected for tenant: {} | MessageId: {} | Status: {}",
                        tenant, messageId, status);
                break;

            case "UNIQUE_MESSAGE":
                logger.info("UNIQUE_MESSAGE: Unique message confirmed for tenant: {} | MessageId: {} | Status: {}",
                        tenant, messageId, status);
                break;

            case "VALIDATION_PASSED":
                logger.info("VALIDATION_PASSED: Message validated successfully for tenant: {} | MessageId: {} | Status: {}",
                        tenant, messageId, status);
                break;

            case "VALIDATION_FAILED":
                logger.error("VALIDATION_FAILED: Message validation failed for tenant: {} | MessageId: {} | Status: {}",
                        tenant, messageId, status);
                break;

            case "MESSAGE_INGESTION_SUCCESS":
                logger.info("MESSAGE_INGESTION_SUCCESS: Message ingested successfully for tenant: {} | MessageId: {} | Status: {}",
                        tenant, messageId, status);
                break;

            case "MESSAGE_PROCESSED":
                logger.info("MESSAGE_PROCESSED: Message processing completed for tenant: {} | MessageId: {} | Status: {}",
                        tenant, messageId, status);
                break;

            case "KAFKA_SEND_SUCCESS":
                logger.info("KAFKA_SEND_SUCCESS: Message sent to Kafka for tenant: {} | MessageId: {} | Status: {}",
                        tenant, messageId, status);
                break;

            case "KAFKA_SEND_FAILED":
                logger.error("KAFKA_SEND_FAILED: Failed to send message to Kafka for tenant: {} | MessageId: {} | Status: {}",
                        tenant, messageId, status);
                break;

            case "PROCESSING_ERROR":
                logger.error("PROCESSING_ERROR: Processing error occurred for tenant: {} | MessageId: {} | Status: {}",
                        tenant, messageId, status);
                break;

            default:
                logger.info("{}: Audit event recorded for tenant: {} | MessageId: {} | Status: {}",
                        eventType, tenant, messageId, status);
                break;
        }

        // Log additional details if present
        if (dto.getDetails() != null && !dto.getDetails().trim().isEmpty()) {
            logger.debug("Event details for {}: {}", eventType, dto.getDetails());
        }
    }
}