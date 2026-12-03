package com.complyvault.policy_engine.service;

import com.complyvault.policy_engine.model.policy.Policy;
import com.complyvault.policy_engine.model.policy.Policy.PolicyType;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PolicyLoader {

    private final PolicyService_old policyService;
    private final ObjectMapper objectMapper;

    /** In-memory cache of loaded policies */
    private List<Policy> policies = new ArrayList<>();

    /**
     * Loads all active policies from the database at startup.
     * Called automatically by Spring after dependency injection.
     */
    @PostConstruct
    public void loadPolicies() {
        log.info("⏳ Starting policy load from DB…");
        try {
            var entities = policyService.listActive();
            log.debug("Retrieved {} active policy entities from DB", entities.size());

            this.policies = entities.stream().map(e -> {
                var p = new Policy();
                p.setRuleId(e.getRuleId());
                p.setVersion(e.getVersion());

                // Normalize type (case-insensitive)
                try {
                    p.setType(PolicyType.valueOf(e.getType().toUpperCase()));
                } catch (IllegalArgumentException ex) {
                    log.warn("Unknown policy type '{}' for ruleId={}. Defaulting to SIMPLE.", e.getType(), e.getRuleId());
                    p.setType(PolicyType.SIMPLE);
                }

                // Normalize field "text" → "body"
                p.setField("text".equalsIgnoreCase(e.getField()) ? "body" : e.getField());
                p.setPattern(e.getPattern());
                p.setDescription(e.getDescription());

                var w = new Policy.When();
                w.setNetworkEquals(e.getNetworkEquals());
                p.setWhen(w);

                log.trace("Mapped entity {} -> {}", e.getRuleId(), p);
                return p;
            }).toList();

            log.info("✅ Successfully loaded {} policy(ies) into memory", policies.size());
        } catch (Exception ex) {
            log.error("❌ Failed to load policies from DB: {}", ex.getMessage(), ex);
            // Optionally rethrow if you want app startup to fail
        }
    }

    /**
     * Returns the in-memory list of policies.
     */
    public List<Policy> getPolicies() {
        log.debug("Fetching {} loaded policies from memory", policies.size());
        return policies;
    }
}




