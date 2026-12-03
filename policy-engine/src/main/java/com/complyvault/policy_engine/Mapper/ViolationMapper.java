package com.complyvault.policy_engine.Mapper;

import com.complyvault.policy_engine.db.ViolationEntity;
import com.complyvault.policy_engine.model.Violation;
import org.springframework.stereotype.Component;

@Component
public final class ViolationMapper {
    private ViolationMapper() {}

    public com.complyvault.policy_engine.model.Violation toDto(
            com.complyvault.policy_engine.db.ViolationEntity e) {
        return com.complyvault.policy_engine.model.Violation.builder()
                .id(e.getId())
                .messageId(e.getMessageId())
                .tenantId(e.getTenantId())
                .ruleId(e.getRuleId())
                .field(e.getField())
                .matchedSample(e.getMatchedSample())
                .description(e.getDescription())
                .detectedAt(e.getDetectedAt())
                .build();
    }

    public ViolationEntity toEntity(Violation violation) {
        return ViolationEntity.builder()
                .messageId(violation.getMessageId())
                .ruleId(violation.getRuleId())
                .tenantId(violation.getTenantId())
                .field(violation.getField())
                .matchedSample(violation.getMatchedSample())
                .description(violation.getDescription())
                .detectedAt(violation.getDetectedAt())
                .status(ViolationEntity.Status.FLAGGED)
                .build();
    }
}
