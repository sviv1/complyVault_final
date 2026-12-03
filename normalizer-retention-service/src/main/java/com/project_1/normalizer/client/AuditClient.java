// src/main/java/com/project_1/normalizer/client/AuditClient.java
package com.project_1.normalizer.client;

import com.project_1.normalizer.dto.AuditEventDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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
     * Asynchronously logs an audit event to the audit service
     */
    public CompletableFuture<Boolean> logEventAsync(AuditEventDTO auditEvent) {
        if (!auditEnabled) {
            logger.debug("Audit service is disabled, skipping log event");
            return CompletableFuture.completedFuture(false);
        }

        return CompletableFuture.supplyAsync(() -> {
            try {
                return logEventSync(auditEvent);
            } catch (Exception e) {
                logger.error("Async audit logging failed for tenant: {}, messageId: {}",
                        auditEvent.getTenantId(), auditEvent.getMessageId(), e);
                return false;
            }
        });
    }

    /**
     * Synchronously logs an audit event to the audit service
     */
    private boolean logEventSync(AuditEventDTO auditEvent) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setAccept(java.util.Arrays.asList(MediaType.APPLICATION_JSON));

            HttpEntity<AuditEventDTO> request = new HttpEntity<>(auditEvent, headers);

            // Call the audit service's logging endpoint
            ResponseEntity<String> response = restTemplate.postForEntity(
                    auditServiceUrl + "/api/audit/log",
                    request,
                    String.class
            );

            if (response.getStatusCode().is2xxSuccessful()) {
                logger.info("✅ Audit event logged: {} for tenant: {}, messageId: {}",
                        auditEvent.getEventType(), auditEvent.getTenantId(), auditEvent.getMessageId());
                return true;
            } else {
                logger.warn("❌ Failed to log audit event. Response status: {}, Body: {}",
                        response.getStatusCode(), response.getBody());
                return false;
            }

        } catch (RestClientException e) {
            logger.error("❌ Audit service communication failed for tenant: {}, messageId: {} - {}",
                    auditEvent.getTenantId(), auditEvent.getMessageId(), e.getMessage());
            return false;
        } catch (Exception e) {
            logger.error("❌ Unexpected error while logging audit event for tenant: {}, messageId: {}",
                    auditEvent.getTenantId(), auditEvent.getMessageId(), e);
            return false;
        }
    }
}