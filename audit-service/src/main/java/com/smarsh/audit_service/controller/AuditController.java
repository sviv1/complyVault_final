package com.smarsh.audit_service.controller;

import com.smarsh.audit_service.dto.AuditEventDTO;
import com.smarsh.audit_service.service.AuditService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST Controller for audit events.
 */
@RestController
@RequestMapping("/api/audit")
public class AuditController {

    private static final Logger logger = LoggerFactory.getLogger(AuditController.class);
    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    /**
     * Accept an audit event and persist it. Returns 201 CREATED on success.
     */
    @PostMapping("/log")
    public ResponseEntity<String> createAudit(@Valid @RequestBody AuditEventDTO dto) {
        try {
            // Enhanced logging to show incoming event details
            logger.info("Received audit event: {} for tenant: {}, messageId: {}",
                    dto.getEventType(), dto.getTenantId(), dto.getMessageId());

            // Log event details if present
            if (dto.getDetails() != null && !dto.getDetails().trim().isEmpty()) {
                logger.debug("Event details: {}", dto.getDetails());
            }

            // Process the audit event
            auditService.record(dto);

            // Enhanced success logging
            logger.info("Successfully processed audit event: {} for tenant: {}, messageId: {}",
                    dto.getEventType(), dto.getTenantId(), dto.getMessageId());

            return ResponseEntity.status(201).body("Audit event logged successfully");

        } catch (Exception e) {
            logger.error("Failed to log audit event: {} for tenant: {}, messageId: {} - Error: {}",
                    dto.getEventType(), dto.getTenantId(), dto.getMessageId(), e.getMessage(), e);

            return ResponseEntity.internalServerError().body("Failed to log audit event");
        }
    }

    /**
     * Health check endpoint
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Audit Service is running");
    }
}