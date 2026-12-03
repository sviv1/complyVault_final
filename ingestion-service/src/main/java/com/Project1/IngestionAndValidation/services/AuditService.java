package com.Project1.IngestionAndValidation.services;

import com.Project1.IngestionAndValidation.client.AuditClient;
import com.Project1.IngestionAndValidation.dto.AuditEventDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class AuditService {
    private static final Logger logger = LoggerFactory.getLogger(AuditService.class);
    private static final String SERVICE_NAME = "IngestionAndValidation";
    private static final String ENDPOINT = "/api/messages";

    @Autowired
    private AuditClient auditClient;

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Generic method to log any event to external audit service
     */
    public void logEvent(String tenantId, String messageId, String network, String eventType, Map<String, Object> details) {
        try {
            String detailsJson = details != null && !details.isEmpty()
                    ? objectMapper.writeValueAsString(details)
                    : null;

            AuditEventDTO auditEvent = AuditEventDTO.builder()
                    .serviceName(SERVICE_NAME)
                    .tenantId(tenantId)
                    .messageId(messageId)
                    .eventType(eventType)
                    .endpoint(ENDPOINT)
                    .status(extractStatus(details))
                    .details(detailsJson)
                    .build();

            auditClient.logEventAsync(auditEvent);
            logger.info("Audit logged: {} for messageId: {}, tenant: {}", eventType, messageId, tenantId);

        } catch (Exception e) {
            logger.error("Failed to prepare audit event for tenant: {}, messageId: {}", tenantId, messageId, e);
        }
    }

    /**
     * Log when message is first received
     */
    public void logMessageReceived(String tenantId, String messageId, String network, int payloadSize) {
        Map<String, Object> details = new HashMap<>();
        details.put("network", network);
        details.put("status", "received");
        details.put("rawPayloadSize", payloadSize);

        logEvent(tenantId, messageId, network, "MESSAGE_RECEIVED", details);
    }

    /**
     * Log when duplicate message is detected
     */
    public void logDuplicateMessage(String tenantId, String messageId, String network) {
        Map<String, Object> details = new HashMap<>();
        details.put("status", "duplicate");
        details.put("reason", "Message already processed");

        logEvent(tenantId, messageId, network, "DUPLICATE_MESSAGE", details);
    }

    /**
     * Log when message is confirmed as unique
     */
    public void logUniqueMessage(String tenantId, String messageId, String network) {
        Map<String, Object> details = new HashMap<>();
        details.put("status", "success");
        details.put("action", "proceeding_to_processing");

        logEvent(tenantId, messageId, network, "UNIQUE_MESSAGE", details);
    }

    /**
     * Log when validation passes
     */
    public void logValidationPassed(String tenantId, String messageId, String network, String validator) {
        Map<String, Object> details = new HashMap<>();
        details.put("status", "success");
        details.put("validator", validator);

        logEvent(tenantId, messageId, network, "VALIDATION_PASSED", details);
    }

    /**
     * Log when validation fails
     */
    public void logValidationFailed(String tenantId, String messageId, String network, String validator, String reason) {
        Map<String, Object> details = new HashMap<>();
        details.put("status", "failed");
        details.put("validator", validator);
        details.put("reason", reason);

        logEvent(tenantId, messageId, network, "VALIDATION_FAILED", details);
    }

    /**
     * Log successful message ingestion
     */
    public void logIngestionSuccess(String tenantId, String messageId, String network) {
        Map<String, Object> details = new HashMap<>();
        details.put("status", "success");
        details.put("action", "message_ingested");

        logEvent(tenantId, messageId, network, "MESSAGE_INGESTION_SUCCESS", details);
    }

    /**
     * Log when message is sent to Kafka successfully
     */
    public void logKafkaSendSuccess(String tenantId, String messageId, String network, String topic) {
        Map<String, Object> details = new HashMap<>();
        details.put("status", "success");
        details.put("action", "sent_to_kafka");
        details.put("topic", topic);

        logEvent(tenantId, messageId, network, "KAFKA_SEND_SUCCESS", details);
    }

    /**
     * Log when Kafka send fails
     */
    public void logKafkaSendFailed(String tenantId, String messageId, String network, String topic, String error) {
        Map<String, Object> details = new HashMap<>();
        details.put("status", "failed");
        details.put("action", "kafka_send_failed");
        details.put("topic", topic);
        details.put("error", error);

        logEvent(tenantId, messageId, network, "KAFKA_SEND_FAILED", details);
    }

    /**
     * Log when complete message processing is successful
     */
    public void logMessageProcessed(String tenantId, String messageId, String network) {
        Map<String, Object> details = new HashMap<>();
        details.put("status", "success");
        details.put("action", "message_processed_completely");

        logEvent(tenantId, messageId, network, "MESSAGE_PROCESSED", details);
    }

    /**
     * Log processing errors
     */
    public void logProcessingError(String tenantId, String messageId, String network, String error) {
        Map<String, Object> details = new HashMap<>();
        details.put("status", "error");
        details.put("error", error);

        logEvent(tenantId, messageId, network, "PROCESSING_ERROR", details);
    }

    /**
     * Extract status from details map for audit service
     */
    private String extractStatus(Map<String, Object> details) {
        if (details != null && details.containsKey("status")) {
            String status = details.get("status").toString().toLowerCase();
            switch (status) {
                case "success":
                case "received":
                case "unique":
                    return "SUCCESS";
                case "failed":
                case "duplicate":
                case "rejected":
                case "error":
                    return "FAILED";
                default:
                    return status.toUpperCase();
            }
        }
        return "SUCCESS";
    }
}