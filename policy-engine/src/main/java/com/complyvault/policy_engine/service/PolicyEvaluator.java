package com.complyvault.policy_engine.service;

import com.complyvault.policy_engine.client.AuditClient;
import com.complyvault.policy_engine.db.ViolationEntity;
import com.complyvault.policy_engine.dto.AuditEventDTO;
import com.complyvault.policy_engine.model.CanonicalMessage;
import com.complyvault.policy_engine.model.Violation;
import com.complyvault.policy_engine.model.policy.Policy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Evaluates loaded policies against an incoming CanonicalMessage.
 * Persists any violations, returns an in-memory copy for downstream workflows,
 * and sends notifications for flagged policies.
 *
 * Audit Strategy: Only logs business-significant events to reduce noise
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PolicyEvaluator {

    private final PolicyLoader policyLoader;
    private final ViolationService violationService;
    private final AuditClient auditClient;
    private final NotificationService notificationService;

    @Value("${audit.detailed:false}")
    private boolean detailedAuditEnabled;

    /**
     * Evaluate a canonical message against all active policies with streamlined audit logging.
     */
    public List<Violation> evaluate(CanonicalMessage message) {
        log.debug("Starting policy evaluation for messageId={} tenant={}", message.getMessageId(), message.getTenantId());

        // Log evaluation start (high-level audit)
        auditEvaluationStarted(message);

        var violations = new ArrayList<Violation>();
        var toPersist = new ArrayList<ViolationEntity>();
        var matchedPolicies = new ArrayList<String>();

        List<Policy> policies = policyLoader.getPolicies();
        log.info("Evaluating {} active policy(ies) for messageId={}", policies.size(), message.getMessageId());

        // Track evaluation stats for summary logging
        int skippedCount = 0;
        int noMatchCount = 0;
        int errorCount = 0;

        for (Policy policy : policies) {
            try {
                // 1. Check "when" condition
                if (policy.getWhen() != null &&
                        policy.getWhen().getNetworkEquals() != null &&
                        !policy.getWhen().getNetworkEquals().equalsIgnoreCase(message.getNetwork())) {

                    log.debug("Skipping policy {} – network '{}' does not match '{}'",
                            policy.getRuleId(), message.getNetwork(), policy.getWhen().getNetworkEquals());
                    skippedCount++;

                    // Only audit individual policy checks if detailed audit is enabled
                    if (detailedAuditEnabled) {
                        auditPolicySkipped(message, policy.getRuleId(), "network_mismatch");
                    }
                    continue;
                }

                // 2. Extract field value
                String fieldValue = extractField(message, policy.getField());
                if (fieldValue == null || fieldValue.isBlank()) {
                    log.debug("Policy {} skipped – field '{}' not found in message", policy.getRuleId(), policy.getField());
                    skippedCount++;

                    if (detailedAuditEnabled) {
                        auditPolicySkipped(message, policy.getRuleId(), "field_not_found");
                    }
                    continue;
                }

                // 3. Apply regex
                Pattern regex = Pattern.compile(policy.getPattern());
                Matcher matcher = regex.matcher(fieldValue);

                if (matcher.find()) {
                    String sample = matcher.group();
                    Instant now = Instant.now();
                    matchedPolicies.add(policy.getRuleId());

                    log.info("Policy {} matched on field '{}' (sample='{}') for messageId={}",
                            policy.getRuleId(), policy.getField(), sample, message.getMessageId());

                    // Build in-memory violation
                    Violation violation = Violation.builder()
                            .messageId(message.getMessageId())
                            .tenantId(message.getTenantId())
                            .ruleId(policy.getRuleId())
                            .field(policy.getField())
                            .matchedSample(sample)
                            .description(policy.getDescription())
                            .detectedAt(now)
                            .build();

                    violations.add(violation);

                    // Prepare DB entity
                    toPersist.add(ViolationEntity.builder()
                            .messageId(message.getMessageId())
                            .tenantId(message.getTenantId())
                            .ruleId(policy.getRuleId())
                            .field(policy.getField())
                            .matchedSample(sample)
                            .description(policy.getDescription())
                            .network(message.getNetwork())
                            .detectedAt(now)
                            .status(ViolationEntity.Status.FLAGGED)
                            .build());

                    // Only audit individual violations if detailed audit is enabled
                    if (detailedAuditEnabled) {
                        auditPolicyMatched(message, policy.getRuleId(), sample);
                    }

                    // Send notification for flagged policy
                    sendNotificationForViolation(message, violation);

                } else {
                    log.debug("Policy {} did not match for field '{}'", policy.getRuleId(), policy.getField());
                    noMatchCount++;

                    if (detailedAuditEnabled) {
                        auditPolicyNoMatch(message, policy.getRuleId());
                    }
                }
            } catch (Exception e) {
                log.error("Error evaluating policy {} for messageId={}: {}",
                        policy.getRuleId(), message.getMessageId(), e.getMessage(), e);
                errorCount++;

                // Always audit errors regardless of detail level
                auditPolicyError(message, policy.getRuleId(), e.getMessage());
            }
        }

        // Persist violations if any
        if (!toPersist.isEmpty()) {
            log.info("Persisting {} violation(s) for messageId={}", toPersist.size(), message.getMessageId());
            violationService.saveAll(toPersist);

            // Audit violations found (business-significant event)
            auditViolationsFound(message, matchedPolicies, violations.size());

            // Send bulk notification if multiple violations
            if (violations.size() > 1) {
                sendBulkNotificationForViolations(message, violations);
            }
        } else {
            log.debug("No violations detected for messageId={}", message.getMessageId());
        }

        // Log evaluation completion with summary (high-level audit)
        auditEvaluationCompleted(message, violations.size(), matchedPolicies, skippedCount, noMatchCount, errorCount);

        log.debug("Policy evaluation completed for messageId={} ({} violation(s) found)",
                message.getMessageId(), violations.size());
        return violations;
    }

    /**
     * Pulls a specific field value from the CanonicalMessage.
     */
    private String extractField(CanonicalMessage msg, String fieldName) {
        if (fieldName == null) {
            log.warn("Null fieldName requested during evaluation for messageId={}", msg.getMessageId());
            return null;
        }

        String f = fieldName.toLowerCase();
        return switch (f) {
            case "subject"      -> msg.getSubject();
            case "body", "text" -> msg.getBody();
            case "from", "sender" -> msg.getSender();
            case "recipients"   -> msg.getRecipients() != null ? String.join(",", msg.getRecipients()) : null;
            default -> {
                log.warn("Unknown field '{}' requested in policy evaluation for messageId={}", fieldName, msg.getMessageId());
                yield null;
            }
        };
    }

    // ----- Notification Helper Methods -----

    private void sendNotificationForViolation(CanonicalMessage message, Violation violation) {
        notificationService.sendPolicyFlaggedNotification(message, violation)
                .thenAccept(success -> {
                    if (success) {
                        log.info("Notification sent for violation: {} messageId: {}",
                                violation.getRuleId(), message.getMessageId());
                    } else {
                        log.warn("Failed to send notification for violation: {} messageId: {}",
                                violation.getRuleId(), message.getMessageId());
                    }
                })
                .exceptionally(throwable -> {
                    log.error("Error sending notification for violation: {} messageId: {} - {}",
                            violation.getRuleId(), message.getMessageId(), throwable.getMessage());
                    return null;
                });
    }

    private void sendBulkNotificationForViolations(CanonicalMessage message, List<Violation> violations) {
        notificationService.sendBulkViolationNotification(message, violations)
                .thenAccept(success -> {
                    if (success) {
                        log.info("Bulk notification sent for {} violations messageId: {}",
                                violations.size(), message.getMessageId());
                    } else {
                        log.warn("Failed to send bulk notification for {} violations messageId: {}",
                                violations.size(), message.getMessageId());
                    }
                })
                .exceptionally(throwable -> {
                    log.error("Error sending bulk notification for violations messageId: {} - {}",
                            message.getMessageId(), throwable.getMessage());
                    return null;
                });
    }

    // ----- Streamlined Audit Helper Methods -----

    /**
     * Always audit - high-level business event
     */
    private void auditEvaluationStarted(CanonicalMessage message) {
        AuditEventDTO auditEvent = AuditEventDTO.builder()
                .serviceName("policy-engine")
                .messageId(message.getMessageId())
                .eventType("POLICY_EVALUATION_STARTED")
                .tenantId(message.getTenantId())
                .endpoint("/api/evaluator/evaluate")
                .status("STARTED")
                .details("Started policy evaluation for message on network: " + message.getNetwork())
                .build();

        auditClient.logEventAsync(auditEvent);
    }

    /**
     * Always audit - high-level business event with summary stats
     */
    private void auditEvaluationCompleted(CanonicalMessage message, int violationCount, List<String> matchedPolicies,
                                          int skippedCount, int noMatchCount, int errorCount) {
        String details = String.format("Evaluation completed. Violations: %d, Matched policies: %s, " +
                        "Skipped: %d, No match: %d, Errors: %d",
                violationCount,
                matchedPolicies.isEmpty() ? "none" : String.join(",", matchedPolicies),
                skippedCount, noMatchCount, errorCount);

        AuditEventDTO auditEvent = AuditEventDTO.builder()
                .serviceName("policy-engine")
                .messageId(message.getMessageId())
                .eventType("POLICY_EVALUATION_COMPLETED")
                .tenantId(message.getTenantId())
                .endpoint("/api/evaluator/evaluate")
                .status(violationCount > 0 ? "VIOLATIONS_FOUND" : "NO_VIOLATIONS")
                .details(details)
                .matchedRulesCount(violationCount)
                .build();

        auditClient.logEventAsync(auditEvent);
    }

    /**
     * Always audit - business-significant event when violations are found
     */
    private void auditViolationsFound(CanonicalMessage message, List<String> matchedPolicies, int count) {
        String details = String.format("Found %d violations. Policies: %s",
                count, String.join(",", matchedPolicies));

        AuditEventDTO auditEvent = AuditEventDTO.builder()
                .serviceName("policy-engine")
                .messageId(message.getMessageId())
                .eventType("POLICY_VIOLATIONS_DETECTED")
                .tenantId(message.getTenantId())
                .endpoint("/api/evaluator/evaluate")
                .status("VIOLATIONS_DETECTED")
                .details(details)
                .matchedRulesCount(count)
                .build();

        auditClient.logEventAsync(auditEvent);
    }

    /**
     * Always audit - errors are always important
     */
    private void auditPolicyError(CanonicalMessage message, String ruleId, String error) {
        AuditEventDTO auditEvent = AuditEventDTO.builder()
                .serviceName("policy-engine")
                .messageId(message.getMessageId())
                .eventType("POLICY_EVALUATION_ERROR")
                .tenantId(message.getTenantId())
                .endpoint("/api/evaluator/evaluate")
                .status("ERROR")
                .details("Policy evaluation failed: " + error)
                .ruleId(ruleId)
                .build();

        auditClient.logEventAsync(auditEvent);
    }

    // ----- Detailed Audit Methods (only when enabled) -----

    /**
     * Only audit if detailed audit is enabled - creates noise otherwise
     */
    private void auditPolicyMatched(CanonicalMessage message, String ruleId, String sample) {
        AuditEventDTO auditEvent = AuditEventDTO.builder()
                .serviceName("policy-engine")
                .messageId(message.getMessageId())
                .eventType("POLICY_FLAGGED")
                .tenantId(message.getTenantId())
                .endpoint("/api/evaluator/evaluate")
                .status("FLAGGED")
                .details("Policy violated. Sample: " + sample)
                .ruleId(ruleId)
                .build();

        auditClient.logEventAsync(auditEvent);
    }

    /**
     * Only audit if detailed audit is enabled - creates noise otherwise
     */
    private void auditPolicyNoMatch(CanonicalMessage message, String ruleId) {
        AuditEventDTO auditEvent = AuditEventDTO.builder()
                .serviceName("policy-engine")
                .messageId(message.getMessageId())
                .eventType("POLICY_NO_MATCH")
                .tenantId(message.getTenantId())
                .endpoint("/api/evaluator/evaluate")
                .status("NO_MATCH")
                .details("Policy has no match with the message")
                .ruleId(ruleId)
                .build();

        auditClient.logEventAsync(auditEvent);
    }

    /**
     * Only audit if detailed audit is enabled - creates noise otherwise
     */
    private void auditPolicySkipped(CanonicalMessage message, String ruleId, String reason) {
        AuditEventDTO auditEvent = AuditEventDTO.builder()
                .serviceName("policy-engine")
                .messageId(message.getMessageId())
                .eventType("POLICY_SKIPPED")
                .tenantId(message.getTenantId())
                .endpoint("/api/evaluator/evaluate")
                .status("SKIPPED")
                .details("Policy skipped due to: " + reason)
                .ruleId(ruleId)
                .build();

        auditClient.logEventAsync(auditEvent);
    }
}