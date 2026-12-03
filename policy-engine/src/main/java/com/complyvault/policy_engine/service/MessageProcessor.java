////this is the refactered code only


package com.complyvault.policy_engine.service;

import com.complyvault.policy_engine.model.AuditLogs;
import com.complyvault.policy_engine.model.CanonicalMessage;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.stereotype.Service;
import com.complyvault.policy_engine.Exceptions.PolicyEvaluationException;
import com.complyvault.policy_engine.Exceptions.AuditLoggingException;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Processes a canonical Kafka message, evaluates policies,
 * and records audit information at every stage.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MessageProcessor {

    private final ObjectMapper mapper;
    private final PolicyEvaluator policyEvaluator;
    private final AuditService auditService;

    public void processMessage(ConsumerRecord<String, String> record) {
        String json = record.value();
        String key = record.key();

        log.debug("Received record: topic={} partition={} offset={} key={} payload-size={}",
                record.topic(), record.partition(), record.offset(), key,
                json != null ? json.length() : 0);

        try {
            CanonicalMessage message = mapper.readValue(json, CanonicalMessage.class);
            final String messageId = nz(message.getMessageId(), key);
            final String tenantId = nz(message.getTenantId(), null);

            log.info("▶ Starting policy evaluation for messageId={} tenant={} topic={} offset={}",
                    messageId, tenantId, record.topic(), record.offset());

            logAudit(tenantId, messageId, "Evaluation", "STARTED", Collections.emptyList(), record);

            policyEvaluator.evaluate(message);

            logAudit(tenantId, messageId, "Evaluation", "SUCCESS", Collections.emptyList(), record);
            log.info("✅ Policy Engine evaluation successful: messageId={} tenant={}", messageId, tenantId);

        } catch (JsonProcessingException e) {
            log.warn("Invalid JSON payload for key={} topic={} offset={}", key, record.topic(), record.offset(), e);
            handleFailure(key, null, record, "InvalidMessageException", e);
        } catch (PolicyEvaluationException e) {
            log.error("Policy evaluation failed: tenant={} key={} topic={} offset={}",
                    e.getTenantId(), key, record.topic(), record.offset(), e);
            handleFailure(key, e.getTenantId(), record, "PolicyEvaluationException", e);
        } catch (AuditLoggingException e) {
            log.error("Audit logging failure: tenant={} key={} topic={} offset={}",
                    e.getTenantId(), key, record.topic(), record.offset(), e);
            handleFailure(key, e.getTenantId(), record, "AuditLoggingException", e);
        } catch (RuntimeException e) {
            log.error("Unexpected runtime error processing key={} topic={} offset={}",
                    key, record.topic(), record.offset(), e);
            handleFailure(key, null, record, "UnexpectedRuntimeException", e);
        }
    }

    private void handleFailure(String messageId,
                               String tenantId,
                               ConsumerRecord<String, String> record,
                               String errorType,
                               Exception e) {
        log.debug("Preparing audit failure log for messageId={} errorType={}", messageId, errorType);

        logAudit(tenantId, messageId, "Evaluation", "FAILED",
                Collections.singletonList(errorType + ": " + e.getMessage()), record);

        log.error("❌ Failed to process canonical message id={} topic={} partition={} offset={}",
                messageId, record.topic(), record.partition(), record.offset(), e);
    }

    private void logAudit(String tenantId,
                          String messageId,
                          String stage,
                          String status,
                          List<String> errors,
                          ConsumerRecord<String, String> record) {
        log.debug("AuditLog: tenant={} messageId={} stage={} status={} errors={}",
                tenantId, messageId, stage, status, errors);

        auditService.log(AuditLogs.builder()
                .logId(UUID.randomUUID().toString())
                .tenantId(tenantId)
                .messageId(messageId)
                .service("policy-engine")
                .stage(stage)
                .status(status)
                .errors(errors)
                .details(Map.of(
                        "sourceTopic", record.topic(),
                        "partition", record.partition(),
                        "offset", record.offset()
                ))
                .build());
    }

    private static String nz(String value, String fallback) {
        return (value == null || value.isBlank()) ? fallback : value;
    }
}



























































//
//package com.complyvault.policy_engine.service;
//
//import com.complyvault.policy_engine.model.AuditLogs;
//import com.complyvault.policy_engine.model.CanonicalMessage;
//import com.fasterxml.jackson.core.JsonProcessingException;
//import com.fasterxml.jackson.databind.ObjectMapper;
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.apache.kafka.clients.consumer.ConsumerRecord;
//import org.springframework.stereotype.Service;
//import com.complyvault.policy_engine.Exceptions.PolicyEvaluationException;
//import com.complyvault.policy_engine.Exceptions.AuditLoggingException;
//
//import java.util.Collections;
//import java.util.List;
//import java.util.Map;
//import java.util.UUID;
//
///**
// * Processes a canonical Kafka message, evaluates policies,
// * and records audit information at every stage.
// */
//@Slf4j
//@Service
//@RequiredArgsConstructor
//public class MessageProcessor {
//
//    private final ObjectMapper mapper;
//    private final PolicyEvaluator policyEvaluator;
//    private final AuditService auditService;
//
//    public void processMessage(ConsumerRecord<String, String> record) {
//        String json = record.value();
//        String key = record.key();
//
//        try {
//            CanonicalMessage message = mapper.readValue(json, CanonicalMessage.class);
//            final String messageId = nz(message.getMessageId(), key);
//            final String tenantId = nz(message.getTenantId(), null);
//
//            // AUDIT: STARTED
//            logAudit(tenantId, messageId, "Evaluation", "STARTED", Collections.emptyList(), record);
//
//            // Policy evaluation may throw its own checked/unchecked exceptions
//            policyEvaluator.evaluate(message);
//
//            // AUDIT: SUCCESS
//            logAudit(tenantId, messageId, "Evaluation", "SUCCESS", Collections.emptyList(), record);
//            log.info("✅ Policy Engine evaluated id={} tenant={}", messageId, tenantId);
//
//        } catch (JsonProcessingException e) {
//            handleFailure(key, null, record, "InvalidMessageException", e);
//        } catch (PolicyEvaluationException e) {
//            handleFailure(key, e.getTenantId(), record, "PolicyEvaluationException", e);
//        } catch (AuditLoggingException e) {
//            handleFailure(key, e.getTenantId(), record, "AuditLoggingException", e);
//        } catch (RuntimeException e) {
//            // keep a narrow fallback for truly unexpected issues
//            handleFailure(key, null, record, "UnexpectedRuntimeException", e);
//        }
//    }
//
//    /**
//     * Common failure handler for audit + log
//     */
//    private void handleFailure(String messageId,
//                               String tenantId,
//                               ConsumerRecord<String, String> record,
//                               String errorType,
//                               Exception e) {
//        logAudit(tenantId, messageId, "Evaluation", "FAILED",
//                Collections.singletonList(errorType + ": " + e.getMessage()), record);
//
//        log.error("❌ Failed to process canonical message id={} topic={} partition={} offset={}",
//                messageId, record.topic(), record.partition(), record.offset(), e);
//    }
//
//    private void logAudit(String tenantId,
//                          String messageId,
//                          String stage,
//                          String status,
//                          List<String> errors,
//                          ConsumerRecord<String, String> record) {
//        auditService.log(AuditLogs.builder()
//                .logId(UUID.randomUUID().toString())
//                .tenantId(tenantId)
//                .messageId(messageId)
//                .service("policy-engine")
//                .stage(stage)
//                .status(status)
//                .errors(errors)
//                .details(Map.of(
//                        "sourceTopic", record.topic(),
//                        "partition", record.partition(),
//                        "offset", record.offset()
//                ))
//                .build());
//    }
//
//    private static String nz(String value, String fallback) {
//        return (value == null || value.isBlank()) ? fallback : value;
//    }
//}







//package com.complyvault.policy_engine.service;
//
//import com.complyvault.policy_engine.model.AuditLogs;
//import com.complyvault.policy_engine.model.CanonicalMessage;
//import com.fasterxml.jackson.databind.ObjectMapper;
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.apache.kafka.clients.consumer.ConsumerRecord;
//import org.springframework.stereotype.Service;
//
//import java.util.Collections;
//import java.util.List;
//import java.util.Map;
//import java.util.UUID;
//
//@Slf4j
//@Service
//@RequiredArgsConstructor
//public class MessageProcessor {
//
//    private final ObjectMapper mapper;
//    private final PolicyEvaluator policyEvaluator;
//    private final AuditService auditService;
//
//    public void processMessage(ConsumerRecord<String, String> record) {
//        String json = record.value();
//        String key = record.key();
//
//        CanonicalMessage message = null;
//        try {
//            message = mapper.readValue(json, CanonicalMessage.class);
//            final String messageId = nz(message.getMessageId(), key);
//            final String tenantId = nz(message.getTenantId(), null);
//
//            // 📝 AUDIT: STARTED
//            logAudit(tenantId, messageId, "Evaluation", "STARTED", Collections.emptyList(), record);
//
//            // ▶️ Evaluate policies
//            policyEvaluator.evaluate(message);
//
//            // ✅ AUDIT: SUCCESS
//            logAudit(tenantId, messageId, "Evaluation", "SUCCESS", Collections.emptyList(), record);
//
//            log.info("✅ Policy Engine evaluated id={} tenant={}", messageId, tenantId);
//
//        } catch (Exception e) {
//            String messageId = (message != null) ? message.getMessageId() : key;
//            String tenantId = (message != null) ? message.getTenantId() : null;
//
//            // ❌ AUDIT: FAILED
//            logAudit(tenantId, messageId, "Evaluation", "FAILED",
//                    Collections.singletonList(e.getClass().getSimpleName() + ": " + e.getMessage()), record);
//
//            log.error("❌ Failed to process canonical message key={} topic={} partition={} offset={}",
//                    key, record.topic(), record.partition(), record.offset(), e);
//        }
//    }
//
//    private void logAudit(String tenantId, String messageId, String stage, String status, List<String> errors, ConsumerRecord<String, String> record) {
//        auditService.log(AuditLogs.builder()
//                .logId(UUID.randomUUID().toString())
//                .tenantId(tenantId)
//                .messageId(messageId)
//                .service("policy-engine")
//                .stage(stage)
//                .status(status)
//                .errors(errors)
//                .details(Map.of(
//                        "sourceTopic", record.topic(),
//                        "partition", record.partition(),
//                        "offset", record.offset()
//                ))
//                .build());
//    }
//
//    private static String nz(String value, String fallback) {
//        return (value == null || value.isBlank()) ? fallback : value;
//    }
//}
