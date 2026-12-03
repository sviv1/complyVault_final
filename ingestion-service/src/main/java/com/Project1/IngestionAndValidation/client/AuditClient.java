package com.Project1.IngestionAndValidation.client;

import com.Project1.IngestionAndValidation.dto.AuditEventDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.concurrent.CompletableFuture;

@Component
public class AuditClient {
    private static final Logger logger = LoggerFactory.getLogger(AuditClient.class);

    @Value("${audit.service.url:http://localhost:8085}")
    private String auditServiceUrl;

    @Value("${audit.service.enabled:true}")
    private boolean auditEnabled;

    private final RestTemplate restTemplate;

    public AuditClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * Log audit event asynchronously (non-blocking)
     */
    public CompletableFuture<Boolean> logEventAsync(AuditEventDTO auditEvent) {
        return CompletableFuture.supplyAsync(() -> logEvent(auditEvent));
    }

    /**
     * Log audit event synchronously - matches your audit service API
     */
    public boolean logEvent(AuditEventDTO auditEvent) {
        if (!auditEnabled) {
            logger.debug("Audit service is disabled, skipping log event");
            return false;
        }

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setAccept(java.util.Arrays.asList(MediaType.APPLICATION_JSON));

            HttpEntity<AuditEventDTO> request = new HttpEntity<>(auditEvent, headers);

            // Call your audit service endpoint: POST /api/audit/log
            ResponseEntity<String> response = restTemplate.postForEntity(
                    auditServiceUrl + "/api/audit/log",
                    request,
                    String.class
            );

            if (response.getStatusCode().is2xxSuccessful()) {
                logger.debug("✅ Audit event logged: {} for tenant: {}, messageId: {}",
                        auditEvent.getEventType(), auditEvent.getTenantId(), auditEvent.getMessageId());
                return true;
            } else {
                logger.warn("❌ Failed to log audit event. Response: {}", response.getBody());
                return false;
            }

        } catch (RestClientException e) {
            logger.error("❌ Audit service communication failed for tenant: {}, messageId: {} - {}",
                    auditEvent.getTenantId(), auditEvent.getMessageId(), e.getMessage());
            return false;
        } catch (Exception e) {
            logger.error("❌ Unexpected error while logging audit event", e);
            return false;
        }
    }

    /**
     * Check if audit service is healthy - matches your health endpoint
     */
    public boolean isHealthy() {
        try {
            ResponseEntity<String> response = restTemplate.getForEntity(
                    auditServiceUrl + "/api/audit/health",
                    String.class
            );
            return response.getStatusCode().is2xxSuccessful();
        } catch (Exception e) {
            logger.warn("Audit service health check failed", e);
            return false;
        }
    }
}