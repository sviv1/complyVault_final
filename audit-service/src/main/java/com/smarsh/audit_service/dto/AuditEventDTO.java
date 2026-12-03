package com.smarsh.audit_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public class AuditEventDTO {

    @NotBlank(message = "Service name is required")
    private String serviceName;

    @NotBlank(message = "Message ID is required")
    private String messageId;

    @NotBlank(message = "Event type is required")
    private String eventType;

    @NotBlank(message = "Tenant ID is required")
    private String tenantId;

    // optional: endpoint that triggered this event
    private String endpoint;

    // SUCCESS / FAILURE / REJECTED etc.
    @NotBlank(message = "Status is required")
    private String status;

    // freeform details
    private String details;

    // optional; if absent, server will set Instant.now()
    private Instant timestamp;

    public AuditEventDTO() {}

    // Constructor for easier testing
    public AuditEventDTO(String serviceName, String messageId, String eventType,
                         String tenantId, String status) {
        this.serviceName = serviceName;
        this.messageId = messageId;
        this.eventType = eventType;
        this.tenantId = tenantId;
        this.status = status;
    }

    // getters & setters
    public String getServiceName() { return serviceName; }
    public void setServiceName(String serviceName) { this.serviceName = serviceName; }

    public String getMessageId() { return messageId; }
    public void setMessageId(String messageId) { this.messageId = messageId; }

    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }

    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }

    public String getEndpoint() { return endpoint; }
    public void setEndpoint(String endpoint) { this.endpoint = endpoint; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }

    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }

    @Override
    public String toString() {
        return "AuditEventDTO{" +
                "serviceName='" + serviceName + '\'' +
                ", messageId='" + messageId + '\'' +
                ", eventType='" + eventType + '\'' +
                ", tenantId='" + tenantId + '\'' +
                ", endpoint='" + endpoint + '\'' +
                ", status='" + status + '\'' +
                ", details='" + details + '\'' +
                ", timestamp=" + timestamp +
                '}';
    }
}