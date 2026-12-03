package com.complyvault.policy_engine.api;

import com.complyvault.policy_engine.dto.AuditEventDTO;
import com.complyvault.policy_engine.model.AuditLogs;
import com.complyvault.policy_engine.service.AuditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/audit")
@RequiredArgsConstructor
public class AuditController {

    private final AuditService auditService;

    /**
     * Endpoint to receive audit events from other microservices (like policy-engine)
     */
    @PostMapping("/log")
    public ResponseEntity<String> logAuditEvent(@RequestBody AuditEventDTO auditEvent) {
        log.info("Received audit event: {} for messageId: {}",
                auditEvent.getEventType(), auditEvent.getMessageId());

        try {
            // Convert AuditEventDTO to your existing AuditLogs format
            Map<String, Object> details = new HashMap<>();
            details.put("tenantId", auditEvent.getTenantId());
            details.put("endpoint", auditEvent.getEndpoint());
            details.put("eventType", auditEvent.getEventType());
            if (auditEvent.getRuleId() != null) {
                details.put("ruleId", auditEvent.getRuleId());
            }
            if (auditEvent.getMatchedRulesCount() != null) {
                details.put("matchedRulesCount", auditEvent.getMatchedRulesCount());
            }
            if (auditEvent.getDetails() != null) {
                details.put("additionalDetails", auditEvent.getDetails());
            }

            AuditLogs auditLog = AuditLogs.builder()
                    .service(auditEvent.getServiceName())
                    .stage("Policy-Evaluation") // or map from eventType
                    .messageId(auditEvent.getMessageId())
                    .status(auditEvent.getStatus())
                    .details(details)
                    .build();

            // Use your existing audit service method
            auditService.log(auditLog);

            return ResponseEntity.ok("Audit event logged successfully");

        } catch (Exception e) {
            log.error("Failed to process audit event for messageId: {} - {}",
                    auditEvent.getMessageId(), e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body("Failed to log audit event: " + e.getMessage());
        }
    }

    /**
     * Health check endpoint for audit service
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> healthCheck() {
        Map<String, String> health = new HashMap<>();
        health.put("status", "UP");
        health.put("service", "audit-service");
        return ResponseEntity.ok(health);
    }
}