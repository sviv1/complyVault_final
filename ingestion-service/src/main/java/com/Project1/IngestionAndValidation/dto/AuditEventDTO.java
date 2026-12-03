package com.Project1.IngestionAndValidation.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditEventDTO {
    private String serviceName;
    private String messageId;
    private String eventType;
    private String tenantId;
    private String endpoint;
    private String status;
    private String details;
    // Timestamp removed - let audit service handle it automatically
}