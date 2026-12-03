package com.complyvault.policy_engine.dto;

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
    private String ruleId; // Additional field for policy engine
    private Integer matchedRulesCount; // Track how many rules matched
}