// src/main/java/com/Project1/normalizer/kafka/NormalizerConsumer.java
package com.project_1.normalizer.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.project_1.normalizer.model.CanonicalMessage;
import com.project_1.normalizer.normaliser_exceptions.JsonParseException;
import com.project_1.normalizer.normaliser_exceptions.ProcessingException;
import com.project_1.normalizer.normaliser_exceptions.ValidationException;
import com.project_1.normalizer.service.AuditService; // Corrected import
import com.project_1.normalizer.service.MessageService;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;


import java.util.UUID;

@Slf4j
@Service
public class NormalizerConsumer {

    private final ObjectMapper objectMapper;
    private final MessageService messageService;
    private final AuditService auditService; // Corrected: Inject AuditService

    @Autowired
    // Corrected: Constructor now expects and injects AuditService
    public NormalizerConsumer(ObjectMapper objectMapper,
                              MessageService messageService,
                              AuditService auditService) {
        this.objectMapper = objectMapper;
        this.messageService = messageService;
        this.auditService = auditService;
    }

    @KafkaListener(topics = "normalizer-topic", groupId = "normalizer-services")
    public void consume(@Payload String messageJson) {
        String messageId = null;
        String traceId = null;
        String tenantId = null; // Ensure tenantId is captured early

        try {
            // Lightweight extraction of messageId and tenantId
            JsonNode root = objectMapper.readTree(messageJson);
            messageId = root.has("messageId") && !root.get("messageId").isNull()
                    ? root.get("messageId").asText()
                    : null;
            tenantId = root.has("tenantId") && !root.get("tenantId").isNull()
                    ? root.get("tenantId").asText()
                    : null;

            // Use messageId as traceId when available for better correlation
            traceId = (messageId != null && !messageId.isBlank()) ? messageId : UUID.randomUUID().toString();
            MDC.put("traceId", traceId);
            if (messageId != null) MDC.put("messageId", messageId);

            // Delegate full processing; returns canonical message
            CanonicalMessage msg = messageService.processRawJson(messageJson);

            // Log successful normalization using the new AuditService
            // Pass the correct tenantId and messageId from the CanonicalMessage if available
            auditService.logNormalizationSuccess(msg.getTenantId(), msg.getMessageId());
            log.info("message.processed messageId={} tenant={} traceId={}",
                    msg.getMessageId(), msg.getTenantId(), traceId);

        } catch (JsonProcessingException e) {
            log.warn("json.parse.error traceId={} messageId={}", traceId, messageId);
            // Log JSON parsing failure using the new AuditService, use captured tenantId
            String idForAudit = (messageId != null && !messageId.isBlank()) ? messageId : traceId;
            auditService.logNormalizationFailed(tenantId, idForAudit, "Failed to parse raw JSON: " + e.getOriginalMessage());
            throw new JsonParseException("Failed to parse raw JSON", e);

        } catch (ValidationException | IllegalArgumentException e) {
            log.warn("validation.error traceId={} messageId={}", traceId, messageId);
            // Include a compact snippet of the payload for diagnostics (first 400 chars)
            try {
                int end = Math.min(400, messageJson != null ? messageJson.length() : 0);
                String snippet = (messageJson != null) ? messageJson.substring(0, end) : "<null>";
                log.warn("validation.payload snippet={}...", snippet);
            } catch (Exception ignore) {
                // best-effort diagnostics
            }
            // Log validation failure using the new AuditService, use captured tenantId
            String idForAudit = (messageId != null && !messageId.isBlank()) ? messageId : traceId;
            auditService.logNormalizationFailed(tenantId, idForAudit, "Validation failed: " + e.getMessage());
            if (e instanceof ValidationException) throw e;
            throw new ValidationException(e.getMessage());

        } catch (Exception e) {
            log.error("processing.error traceId={} messageId={}", traceId, messageId, e);
            // Log generic processing error using the new AuditService, use captured tenantId
            String idForAudit = (messageId != null && !messageId.isBlank()) ? messageId : traceId;
            auditService.logNormalizationFailed(tenantId, idForAudit, "Unexpected processing error: " + e.getMessage());
            throw new ProcessingException("Unexpected processing error", e);

        } finally {
            // Clear MDC context to prevent data leakage between requests
            MDC.clear();
        }
    }
}