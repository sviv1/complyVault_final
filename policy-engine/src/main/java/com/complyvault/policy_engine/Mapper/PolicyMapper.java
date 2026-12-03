package com.complyvault.policy_engine.Mapper;


import com.complyvault.policy_engine.db.PolicyEntity;
import com.complyvault.policy_engine.model.policy.Policy;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PolicyMapper {

    /** Converts DTO to DB entity */
    public PolicyEntity toPolicyEntity(Policy dto) {
        if (dto == null) return null;

        PolicyEntity entity = new PolicyEntity();
        entity.setRuleId(dto.getRuleId());
        entity.setVersion(dto.getVersion());
        entity.setType(dto.getType() != null ? dto.getType().name() : null);
        entity.setField(dto.getField());
        entity.setPattern(dto.getPattern());
        entity.setDescription(dto.getDescription());

        if (dto.getWhen() != null) {
            //entity.setWhenNetworkEquals(dto.getWhen().getNetworkEquals());
            entity.setNetworkEquals(dto.getWhen().getNetworkEquals());
        }
        // defaults
        entity.setEnabled(true);
        return entity;
    }

    /** Converts DB entity to DTO */
    public Policy toPolicy(PolicyEntity entity) {
        if (entity == null) {
            return null;
        }

        Policy dto = new Policy();
        dto.setRuleId(entity.getRuleId());
        dto.setVersion(entity.getVersion());

        if (entity.getType() != null) {
            dto.setType(Policy.PolicyType.valueOf(entity.getType()));
        }

        // Set fields that are directly on the entity
        dto.setField(entity.getField());
        dto.setPattern(entity.getPattern());
        dto.setDescription(entity.getDescription());

        // Handle nested 'When' object
        if (entity.getNetworkEquals() != null) {
            Policy.When when = new Policy.When();
            when.setNetworkEquals(entity.getNetworkEquals());
            dto.setWhen(when);
        }

        return dto;
    }
}

