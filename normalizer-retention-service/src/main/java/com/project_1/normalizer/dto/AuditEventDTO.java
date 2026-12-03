package com.project_1.normalizer.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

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

    @Builder.Default
    private String timestamp = Instant.now().toString();
}