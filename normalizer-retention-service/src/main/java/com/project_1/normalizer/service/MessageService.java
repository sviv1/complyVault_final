// src/main/java/com/project_1/normalizer/service/MessageService.java
package com.project_1.normalizer.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.project_1.normalizer.kafka.ComplianceProducer;
import com.project_1.normalizer.kafka.elasticSearchProducer;
import com.project_1.normalizer.model.CanonicalMessage;
import com.project_1.normalizer.model.UniqueId;
import com.project_1.normalizer.normaliser_exceptions.JsonParseException;
import com.project_1.normalizer.normaliser_exceptions.ProcessingException;
import com.project_1.normalizer.normaliser_exceptions.ValidationException;
import com.project_1.normalizer.repository.UniqueIdRepository;
import com.project_1.normalizer.util.CanonicalMessageMapper;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
public class MessageService {

    private final ObjectMapper objectMapper;
    private final CanonicalMessageMapper canonicalMessageMapper;
    private final List<StorageService> storageServices;
    private final ComplianceProducer complianceProducer;
    public final elasticSearchProducer elasticSearchProducer;
    private final AuditService auditService;
    private final UniqueIdRepository uniqueIdRepository;

    @Autowired
    public MessageService(ObjectMapper objectMapper,
                          CanonicalMessageMapper canonicalMessageMapper,
                          List<StorageService> storageServices,
                          ComplianceProducer complianceProducer, elasticSearchProducer elasticSearchProducer,
                          AuditService auditService,
                          UniqueIdRepository uniqueIdRepository) {
        this.objectMapper = objectMapper;
        this.canonicalMessageMapper = canonicalMessageMapper;
        this.storageServices = storageServices;
        this.complianceProducer = complianceProducer;
        this.elasticSearchProducer = elasticSearchProducer;
        this.auditService = auditService;
        this.uniqueIdRepository = uniqueIdRepository;
    }

    /**
     * Orchestrates full pipeline:
     * 1) Parse raw JSON
     * 2) Canonicalize into CanonicalMessage
     * 3) Audit canonicalization
     * 4) Store in multiple storage targets
     * 5) Publish downstream (Kafka)
     * 6) Save uniqueId for idempotency
     *
     * @param json raw JSON produced by ingestion
     * @return canonicalized message
     */
    public CanonicalMessage processRawJson(String json) {
        CanonicalMessage message;
        String tempTenantId = null;
        String tempMessageId = null;

        try {
            JsonNode root = objectMapper.readTree(json);

            // Extract basic identifiers early for audit logging
            if (root.has("tenantId") && !root.get("tenantId").isNull()) {
                tempTenantId = root.get("tenantId").asText();
            }
            if (root.has("messageId") && !root.get("messageId").isNull()) {
                tempMessageId = root.get("messageId").asText();
            }

            // Basic validation: accept 'network' at root or under 'payload.network'
            boolean hasNetwork = (root.has("network") && !root.get("network").isNull());
            if (!hasNetwork && root.has("payload") && root.get("payload").isObject()) {
                JsonNode p = root.get("payload");
                hasNetwork = p.has("network") && !p.get("network").isNull();
            }
            if (!hasNetwork) {
                throw new ValidationException("Missing required field: network");
            }

            message = canonicalMessageMapper.map(root);

            // Validate canonicalized message
            if (message.getMessageId() == null || message.getMessageId().isBlank()) {
                throw new ValidationException("messageId is required on CanonicalMessage");
            }

        } catch (JsonProcessingException e) {
            log.warn("json.parse.failed", e);
            // Log JSON parsing error
            auditService.logJsonParseError(tempTenantId, tempMessageId, e.getOriginalMessage());
            throw new JsonParseException("Failed to parse raw JSON", e);
        } catch (ValidationException e) {
            log.warn("validation.failed messageId={} reason={}", tempMessageId, e.getMessage());
            // Log as validation failure (not a processing error)
            auditService.logValidationFailed(tempTenantId, tempMessageId, "Validation failed: " + e.getMessage());
            throw e;
        }

        // Idempotency check: if already processed, skip expensive operations
        try {
            if (isAlreadyProcessed(message.getMessageId())) {
                log.info("message.duplicate skipped messageId={}", message.getMessageId());
                // Log duplicate message detection
                auditService.logMessageDuplicate(message.getTenantId(), message.getMessageId());
                return message;
            }
        } catch (Exception e) {
            log.error("uniqueid.check.failed messageId={}", message.getMessageId(), e);
            auditService.logProcessingError(message.getTenantId(), message.getMessageId(), "Failed checking idempotency: " + e.getMessage());
            throw new ProcessingException("Failed checking idempotency", e);
        }

        // Now do the fan-out: audit, store, publish, persist id
        try {
            // Log successful canonicalization
            auditService.logMessageCanonicalized(message.getTenantId(), message.getMessageId(), json.length());

            // Store in all configured storage services
            storageServices.forEach(storage -> {
                try {
                    storage.store(message, json);
                } catch (Exception e) {
                    log.error("storage.failed messageId={} storage={}", message.getMessageId(), storage.getClass().getSimpleName(), e);
                    // Note: We don't fail the entire process for storage issues in this implementation
                    auditService.logProcessingError(message.getTenantId(), message.getMessageId(),
                            "Storage failed for " + storage.getClass().getSimpleName() + ": " + e.getMessage());
                }
            });

            // Send to compliance topic
            complianceProducer.sendMessage(message);

            // Send to elastic search topic
            elasticSearchProducer.sendMessage(message);


            // Save unique ID for idempotency
            uniqueIdRepository.save(new UniqueId(message.getMessageId()));

            log.info("message.processed messageId={} tenant={}", message.getMessageId(), message.getTenantId());

            return message;

        } catch (ValidationException ve) {
            log.warn("message.validation.failed messageId={} reason={}", message.getMessageId(), ve.getMessage());
            auditService.logProcessingError(message.getTenantId(), message.getMessageId(), "Validation failed: " + ve.getMessage());
            throw ve;
        } catch (Exception e) {
            log.error("message.processing.failed messageId={}", message.getMessageId(), e);
            auditService.logProcessingError(message.getTenantId(), message.getMessageId(), "Unexpected error during message processing: " + e.getMessage());
            throw new ProcessingException("Unexpected error during message processing", e);
        }
    }

    private boolean isAlreadyProcessed(String messageId) {
        if (messageId == null) return false;
        Optional<UniqueId> existing = uniqueIdRepository.findById(messageId);
        return existing.isPresent();
    }
}