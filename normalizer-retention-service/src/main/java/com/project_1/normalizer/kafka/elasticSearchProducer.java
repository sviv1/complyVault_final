package com.project_1.normalizer.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.project_1.normalizer.model.CanonicalMessage;
import com.project_1.normalizer.normaliser_exceptions.ProcessingException;
import com.project_1.normalizer.service.AuditService;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.internals.RecordHeader;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
//public class ComplianceProducer {
public class elasticSearchProducer {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final AuditService auditService; // Changed from AuditClient to AuditService

    @Value("${app.kafka.topics.elastic:elasticsearch-topic}")
    private String topic;

    public elasticSearchProducer(KafkaTemplate<String, String> kafkaTemplate,
                              ObjectMapper objectMapper,
                              AuditService auditService) { // Changed parameter type
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.auditService = auditService;
    }

    public void sendMessage(CanonicalMessage message) {
        Objects.requireNonNull(message, "message must not be null");

        final String messageId = Objects.requireNonNullElse(message.getMessageId(), "");
        final String tenantId  = Objects.requireNonNullElse(message.getTenantId(), "");
        final String network   = Objects.requireNonNullElse(message.getNetwork(), "");

        if (!messageId.isBlank()) MDC.put("messageId", messageId);
        if (!tenantId.isBlank())  MDC.put("tenant", tenantId);
        MDC.put("traceId", messageId.isBlank() ? MDC.get("traceId") : messageId);

        try {
            // 1) serialize CanonicalMessage
            String payload = objectMapper.writeValueAsString(message);

            // 2) build record
            ProducerRecord<String, String> record = new ProducerRecord<>(topic, messageId, payload);

            // 3) add headers
            record.headers()
                    .add(new RecordHeader("messageId", messageId.getBytes(StandardCharsets.UTF_8)))
                    .add(new RecordHeader("tenantId", tenantId.getBytes(StandardCharsets.UTF_8)))
                    .add(new RecordHeader("network",  network.getBytes(StandardCharsets.UTF_8)));

            // 4) async send with CompletableFuture
            CompletableFuture<SendResult<String, String>> future = kafkaTemplate.send(record);

            future.whenComplete((result, ex) -> {
                if (ex != null) {
                    log.error("kafka.produce.error topic={} key={} tenant={}", topic, messageId, tenantId, ex);
                    // Use AuditService instead of AuditClient
                    Map<String, Object> details = new HashMap<>();
                    details.put("status", "failed");
                    details.put("topic", topic);
                    details.put("error", ex.getMessage());
                    auditService.logEvent(tenantId, messageId, "ComplianceProducer", "COMPLIANCE_PUBLISH_FAILED", details);
                } else {
                    var md = result.getRecordMetadata();
                    log.info("kafka.produce.ok topic={} partition={} offset={} key={} tenant={}",
                            md.topic(), md.partition(), md.offset(), messageId, tenantId);
                    // Use AuditService instead of AuditClient
                    Map<String, Object> details = new HashMap<>();
                    details.put("status", "success");
                    details.put("topic", md.topic());
                    details.put("partition", md.partition());
                    details.put("offset", md.offset());
                    auditService.logEvent(tenantId, messageId, "ComplianceProducer", "COMPLIANCE_PUBLISHED", details);
                }
            });

        } catch (JsonProcessingException e) {
            log.warn("serialize.failed messageId={} tenant={} reason={}", messageId, tenantId, e.getOriginalMessage());
            // Use AuditService instead of AuditClient
            Map<String, Object> details = new HashMap<>();
            details.put("status", "failed");
            details.put("error", e.getOriginalMessage());
            auditService.logEvent(tenantId, messageId, "ComplianceProducer", "SERIALIZATION_ERROR", details);
            throw new ProcessingException("Failed to serialize CanonicalMessage", e);

        } catch (Exception e) {
            log.error("producer.unexpected_failure messageId={} tenant={}", messageId, tenantId, e);
            // Use AuditService instead of AuditClient
            Map<String, Object> details = new HashMap<>();
            details.put("status", "failed");
            details.put("error", e.getMessage());
            auditService.logEvent(tenantId, messageId, "ComplianceProducer", "COMPLIANCE_PUBLISH_FAILED", details);
            throw new ProcessingException("Unexpected failure in ComplianceProducer", e);

        } finally {
            MDC.clear();
        }
    }
}
