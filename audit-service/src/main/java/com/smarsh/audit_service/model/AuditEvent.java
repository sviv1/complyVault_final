package com.smarsh.audit_service.model;

import java.time.Instant;
import java.util.Objects;

public class AuditEvent {
    private String id;
    private String serviceName;
    private String messageId;
    private String eventType;
    private String tenantId;
    private String endpoint;
    private String status;
    private String details;
    private Instant timestamp;

    // Default constructor
    public AuditEvent() {}

    // Constructor with all fields (keeping your original constructor)
    public AuditEvent(String serviceName, String messageId, String eventType,
                      String tenantId, String endpoint, String status,
                      String details, Instant timestamp) {
        this.serviceName = Objects.requireNonNull(serviceName, "Service name cannot be null");
        this.messageId = Objects.requireNonNull(messageId, "Message ID cannot be null");
        this.eventType = Objects.requireNonNull(eventType, "Event type cannot be null");
        this.tenantId = Objects.requireNonNull(tenantId, "Tenant ID cannot be null");
        this.endpoint = endpoint;
        this.status = Objects.requireNonNull(status, "Status cannot be null");
        this.details = details;
        this.timestamp = Objects.requireNonNull(timestamp, "Timestamp cannot be null");
    }

    // Getters
    public String getId() { return id; }
    public String getServiceName() { return serviceName; }
    public String getMessageId() { return messageId; }
    public String getEventType() { return eventType; }
    public String getTenantId() { return tenantId; }
    public String getEndpoint() { return endpoint; }
    public String getStatus() { return status; }
    public String getDetails() { return details; }
    public Instant getTimestamp() { return timestamp; }

    // Setters (added for flexibility)
    public void setId(String id) { this.id = id; }
    public void setServiceName(String serviceName) { this.serviceName = serviceName; }
    public void setMessageId(String messageId) { this.messageId = messageId; }
    public void setEventType(String eventType) { this.eventType = eventType; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public void setEndpoint(String endpoint) { this.endpoint = endpoint; }
    public void setStatus(String status) { this.status = status; }
    public void setDetails(String details) { this.details = details; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AuditEvent that = (AuditEvent) o;
        return Objects.equals(serviceName, that.serviceName) &&
                Objects.equals(messageId, that.messageId) &&
                Objects.equals(eventType, that.eventType) &&
                Objects.equals(tenantId, that.tenantId) &&
                Objects.equals(endpoint, that.endpoint) &&
                Objects.equals(status, that.status) &&
                Objects.equals(details, that.details) &&
                Objects.equals(timestamp, that.timestamp);
    }

    @Override
    public int hashCode() {
        return Objects.hash(serviceName, messageId, eventType, tenantId, endpoint, status, details, timestamp);
    }

    @Override
    public String toString() {
        return "AuditEvent{" +
                "id='" + id + '\'' +
                ", serviceName='" + serviceName + '\'' +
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