// src/main/java/com/project_1/normalizer/service/AuditService.java
package com.project_1.normalizer.service;

import com.project_1.normalizer.client.AuditClient;
import com.project_1.normalizer.dto.AuditEventDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class AuditService {
    private static final Logger logger = LoggerFactory.getLogger(AuditService.class);
    private static final String SERVICE_NAME = "Normalizer";

    private final AuditClient auditClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    public AuditService(AuditClient auditClient) {
        this.auditClient = auditClient;
    }

    /**
     * Generic method to prepare and send an audit event.
     * Returns the built AuditEventDTO so callers can consistently log the same normalized IDs.
     */
    public AuditEventDTO logEvent(String tenantId, String messageId, String endpoint, String eventType, Map<String, Object> details) {
        try {
            // Normalize identifiers to avoid downstream 400s when inputs are missing
            String safeTenantId = (tenantId != null && !tenantId.isBlank()) ? tenantId : "unknown";
            String safeMessageId = (messageId != null && !messageId.isBlank()) ? messageId : UUID.randomUUID().toString();

            String detailsJson = null;
            if (details != null && !details.isEmpty()) {
                detailsJson = objectMapper.writeValueAsString(details);
            }

            AuditEventDTO auditEvent = AuditEventDTO.builder()
                    .serviceName(SERVICE_NAME)
                    .tenantId(safeTenantId)
                    .messageId(safeMessageId)
                    .eventType(eventType)
                    .endpoint(endpoint)
                    .status(extractStatus(details))
                    .details(detailsJson)
                    .build();

            // Send the event asynchronously
            auditClient.logEventAsync(auditEvent);

            // Local logging for immediate visibility
            logger.info("📋 Audit event queued: Type='{}', Tenant='{}', MessageID='{}', Endpoint='{}'",
                    eventType, safeTenantId, safeMessageId, endpoint);

            return auditEvent;

        } catch (Exception e) {
            logger.error("❌ Failed to prepare or queue audit event for Tenant='{}', MessageID='{}', EventType='{}'",
                    tenantId, messageId, eventType, e);
            return null;
        }
    }

    /**
     * Logs JSON parsing errors
     */
    public void logJsonParseError(String tenantId, String messageId, String errorMessage) {
        Map<String, Object> details = new HashMap<>();
        details.put("status", "failed");
        details.put("error", errorMessage);
        details.put("timestamp", Instant.now().toString());

        AuditEventDTO event = logEvent(tenantId, messageId, "MessageService", "JSON_PARSE_ERROR", details);
        String logTenant = event != null ? event.getTenantId() : (tenantId != null ? tenantId : "unknown");
        String logMessage = event != null ? event.getMessageId() : (messageId != null ? messageId : "generated");
        logger.warn("🚨 JSON_PARSE_ERROR logged for tenant='{}', messageId='{}'", logTenant, logMessage);
    }

    /**
     * Logs when a duplicate message is detected
     */
    public void logMessageDuplicate(String tenantId, String messageId) {
        Map<String, Object> details = new HashMap<>();
        details.put("status", "skipped");
        details.put("action", "duplicate_detected");
        details.put("timestamp", Instant.now().toString());

        AuditEventDTO event = logEvent(tenantId, messageId, "MessageService", "MESSAGE_DUPLICATE", details);
        String logTenant = event != null ? event.getTenantId() : (tenantId != null ? tenantId : "unknown");
        String logMessage = event != null ? event.getMessageId() : (messageId != null ? messageId : "generated");
        logger.info("🔄 MESSAGE_DUPLICATE logged for tenant='{}', messageId='{}'", logTenant, logMessage);
    }

    /**
     * Logs successful message canonicalization
     */
    public void logMessageCanonicalized(String tenantId, String messageId, int rawPayloadSize) {
        Map<String, Object> details = new HashMap<>();
        details.put("status", "success");
        details.put("action", "message_canonicalized");
        details.put("rawPayloadSize", rawPayloadSize);
        details.put("timestamp", Instant.now().toString());

        AuditEventDTO event = logEvent(tenantId, messageId, "MessageService", "CANONICALIZED", details);
        String logTenant = event != null ? event.getTenantId() : (tenantId != null ? tenantId : "unknown");
        String logMessage = event != null ? event.getMessageId() : (messageId != null ? messageId : "generated");
        logger.info("✅ CANONICALIZED logged for tenant='{}', messageId='{}', size={}", logTenant, logMessage, rawPayloadSize);
    }

    /**
     * Logs processing errors
     */
    public void logProcessingError(String tenantId, String messageId, String errorMessage) {
        Map<String, Object> details = new HashMap<>();
        details.put("status", "failed");
        details.put("error", errorMessage);
        details.put("timestamp", Instant.now().toString());

        AuditEventDTO event = logEvent(tenantId, messageId, "MessageService", "PROCESSING_ERROR", details);
        String logTenant = event != null ? event.getTenantId() : (tenantId != null ? tenantId : "unknown");
        String logMessage = event != null ? event.getMessageId() : (messageId != null ? messageId : "generated");
        logger.error("💥 PROCESSING_ERROR logged for tenant='{}', messageId='{}', error='{}'", logTenant, logMessage, errorMessage);
    }

    /**
     * Logs validation failures originating from MessageService with WARN severity to reduce noise.
     */
    public void logValidationFailed(String tenantId, String messageId, String reason) {
        Map<String, Object> details = new HashMap<>();
        details.put("status", "failed");
        details.put("reason", reason);
        details.put("timestamp", Instant.now().toString());

        AuditEventDTO event = logEvent(tenantId, messageId, "MessageService", "VALIDATION_FAILED", details);
        String logTenant = event != null ? event.getTenantId() : (tenantId != null ? tenantId : "unknown");
        String logMessage = event != null ? event.getMessageId() : (messageId != null ? messageId : "generated");
        logger.warn("🧪 VALIDATION_FAILED logged for tenant='{}', messageId='{}', reason='{}'", logTenant, logMessage, reason);
    }

    /**
     * Logs successful normalization (from Kafka consumer)
     */
    public void logNormalizationSuccess(String tenantId, String messageId) {
        Map<String, Object> details = new HashMap<>();
        details.put("status", "success");
        details.put("action", "message_normalized");
        details.put("timestamp", Instant.now().toString());

        AuditEventDTO event = logEvent(tenantId, messageId, "KafkaConsumer", "NORMALIZATION_SUCCESS", details);
        String logTenant = event != null ? event.getTenantId() : (tenantId != null ? tenantId : "unknown");
        String logMessage = event != null ? event.getMessageId() : (messageId != null ? messageId : "generated");
        logger.info("🎯 NORMALIZATION_SUCCESS logged for tenant='{}', messageId='{}'", logTenant, logMessage);
    }

    /**
     * Logs normalization failures (from Kafka consumer)
     */
    public void logNormalizationFailed(String tenantId, String messageId, String reason) {
        Map<String, Object> details = new HashMap<>();
        details.put("status", "failed");
        details.put("reason", reason);
        details.put("timestamp", Instant.now().toString());

        AuditEventDTO event = logEvent(tenantId, messageId, "KafkaConsumer", "NORMALIZATION_FAILED", details);
        String logTenant = event != null ? event.getTenantId() : (tenantId != null ? tenantId : "unknown");
        String logMessage = event != null ? event.getMessageId() : (messageId != null ? messageId : "generated");
        logger.warn("⚠️ NORMALIZATION_FAILED logged for tenant='{}', messageId='{}', reason='{}'", logTenant, logMessage, reason);
    }

    /**
     * Extracts standardized status from details map
     */
    private String extractStatus(Map<String, Object> details) {
        if (details != null && details.containsKey("status")) {
            String status = details.get("status").toString().toLowerCase();
            switch (status) {
                case "success":
                    return "SUCCESS";
                case "failed":
                case "error":
                    return "FAILED";
                case "skipped":
                    return "SKIPPED";
                default:
                    return status.toUpperCase();
            }
        }
        return "SUCCESS"; // Default status
    }
}