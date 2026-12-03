package com.complyvault.policy_engine.service;

import com.complyvault.policy_engine.db.PolicyRepository;
import com.complyvault.policy_engine.Exceptions.PolicyNotFoundException;
import com.complyvault.policy_engine.Mapper.PolicyMapper;
import com.complyvault.policy_engine.model.policy.Policy;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PolicyServiceImpl implements PolicyService {

    private final PolicyRepository policyRepository;
    private final PolicyMapper policyMapper;

    @Override
    public List<Policy> listAll() {
        log.debug("Fetching all policies from DB…");
        var policies = policyRepository.findAll().stream()
                .map(policyMapper::toPolicy)
                .collect(Collectors.toList());
        log.info("Fetched {} policy(ies) from DB", policies.size());
        return policies;
    }

    @Override
    public Policy create(Policy policy) {
        log.info("Creating new policy with ruleId={}", policy.getRuleId());
        try {
            var entity = policyMapper.toPolicyEntity(policy);
            var savedEntity = policyRepository.save(entity);
            log.debug("Policy persisted: {}", savedEntity);
            return policyMapper.toPolicy(savedEntity);
        } catch (Exception ex) {
            log.error("Failed to create policy with ruleId={}: {}", policy.getRuleId(), ex.getMessage(), ex);
            throw ex;
        }
    }

    @Override
    public Policy update(String policyId, Policy policy) {
        log.info("Updating policy with ruleId={}", policyId);
        var existingEntity = policyRepository.findByRuleId(policyId)
                .orElseThrow(() -> {
                    log.warn("Policy with ruleId={} not found for update", policyId);
                    return new PolicyNotFoundException("Policy with ID " + policyId + " not found.");
                });

        // map incoming fields
        existingEntity.setRuleId(policy.getRuleId());
        existingEntity.setVersion(policy.getVersion());
        existingEntity.setType(policy.getType().toString());
        existingEntity.setNetworkEquals(policy.getWhen().getNetworkEquals());
        existingEntity.setField(policy.getField());
        existingEntity.setPattern(policy.getPattern());
        existingEntity.setDescription(policy.getDescription());
        existingEntity.setEnabled(true); // or policy.isEnabled()

        var updatedEntity = policyRepository.save(existingEntity);
        log.info("Successfully updated policy with ruleId={}", policyId);
        log.debug("Updated entity: {}", updatedEntity);
        return policyMapper.toPolicy(updatedEntity);
    }

    @Override
    public Policy findById(String policyId) throws PolicyNotFoundException {
        log.debug("Fetching policy with ruleId={}", policyId);
        UUID policyUuid = UUID.fromString(policyId);
        var entity = policyRepository.findByRuleId(policyId)
                .orElseThrow(() -> {
                    log.warn("Policy with ruleId={} not found", policyId);
                    return new PolicyNotFoundException("Policy with ID " + policyUuid + " not found.");
                });

        log.info("Found policy with ruleId={}", policyId);
        return policyMapper.toPolicy(entity);
    }

    @Override
    public void setEnabled(String policyId, boolean enabled) {
        log.info("Setting enabled={} for policy with ruleId={}", enabled, policyId);
        var entity = policyRepository.findByRuleId(policyId)
                .orElseThrow(() -> {
                    log.warn("Policy with ruleId={} not found for enabling/disabling", policyId);
                    return new PolicyNotFoundException("Policy with ID " + policyId + " not found.");
                });

        entity.setEnabled(enabled);
        policyRepository.save(entity);
        log.debug("Policy {} set to enabled={}", policyId, enabled);
    }

    @Override
    @Transactional
    public void delete(String policyId) {
        log.info("Deleting policy with ruleId={}", policyId);
        try {
            UUID.fromString(policyId); // validates
        } catch (IllegalArgumentException ex) {
            log.error("Invalid policyId '{}' for deletion", policyId, ex);
            throw new IllegalArgumentException("PolicyId must be a valid UUID string, received: " + policyId, ex);
        }

        var policyEntity = policyRepository.findByRuleId(policyId)
                .orElseThrow(() -> {
                    log.warn("Policy with ruleId={} not found for deletion", policyId);
                    return new PolicyNotFoundException("Policy with ruleId " + policyId + " not found for deletion.");
                });

        policyRepository.delete(policyEntity);
        log.info("Policy with ruleId={} successfully deleted", policyId);
    }
}








//package com.complyvault.policy_engine.service;
//
//import com.complyvault.policy_engine.db.PolicyRepository;
////import com.complyvault.policy_engine.exceptions.PolicyNotFoundException;
//import com.complyvault.policy_engine.Exceptions.PolicyNotFoundException;
//import com.complyvault.policy_engine.Mapper.PolicyMapper;
//
//import com.complyvault.policy_engine.model.policy.Policy;
//import jakarta.transaction.Transactional;
//import lombok.RequiredArgsConstructor;
//import org.springframework.stereotype.Service;
//import java.util.List;
//import java.util.UUID;
//import java.util.stream.Collectors;
//
//@Service
//@RequiredArgsConstructor
//public class PolicyServiceImpl implements PolicyService {
//
//    private final PolicyRepository policyRepository;
//    private final PolicyMapper policyMapper;
//
//    @Override
//    public List<Policy> listAll() {
//        return policyRepository.findAll().stream()
//                .map(policyMapper::toPolicy)
//                .collect(Collectors.toList());
//    }
//
//    @Override
//    public Policy create(Policy policy) {
//        // You should have some validation logic here before saving
//        var entity = policyMapper.toPolicyEntity(policy);
//        var savedEntity = policyRepository.save(entity);
//        return policyMapper.toPolicy(savedEntity);
//    }
//
//    @Override
//    public Policy update(String policyId, Policy policy) {
//        // fetch existing entity (by UUID or ruleId — adapt as per repository)
//        var existingEntity = policyRepository.findByRuleId(policyId)
//                .orElseThrow(() -> new PolicyNotFoundException(
//                        "Policy with ID " + policyId + " not found."));
//
//        // Map all updatable fields from DTO → Entity
//        existingEntity.setRuleId(policy.getRuleId());       // UUID (or String) as stored
//        existingEntity.setVersion(policy.getVersion());
//        existingEntity.setType(policy.getType().toString());           // e.g., REGEX, SIMPLE
//        existingEntity.setNetworkEquals(policy.getWhen().getNetworkEquals());           // may be JSON or an embedded object
//        existingEntity.setField(policy.getField());
//        existingEntity.setPattern(policy.getPattern());
//        existingEntity.setDescription(policy.getDescription());
//
//        // handle other flags
//        existingEntity.setEnabled(true); // or policy.isEnabled() if you want dynamic
//
//        // persist
//        System.out.println("Existing Entity: " + existingEntity);
//        var updatedEntity = policyRepository.save(existingEntity);
//
//        return policyMapper.toPolicy(updatedEntity);
//    }
//
//
//
//    @Override
//    public Policy findById(String policyId) throws PolicyNotFoundException {
//        UUID policyUuid = UUID.fromString(policyId);   // convert once
//
//        var entity = policyRepository.findByRuleId(policyId)   // <-- use UUID here
//                .orElseThrow(() -> new PolicyNotFoundException(
//                        "Policy with ID " + policyUuid + " not found."
//                ));
//
//        return policyMapper.toPolicy(entity);
//    }
//
//
//    @Override
//    public void setEnabled(String policyId, boolean enabled) {
//        var entity = policyRepository.findByRuleId(policyId)
//                .orElseThrow(() -> new PolicyNotFoundException("Policy with ID " + policyId + " not found."));
//        entity.setEnabled(enabled);
//        policyRepository.save(entity);
//    }
//
////    @Override
////    public void delete(String policyId) {
////        if (!policyRepository.existsById(policyId)) {
////            throw new PolicyNotFoundException("Policy with ID " + policyId + " not found for deletion.");
////        }
////        policyRepository.deleteById(policyId);
////    }
//
//
//    @Override
//    @Transactional
//    public void delete(String policyId) {
//        UUID ruleUuid;
//        try {
//            ruleUuid = UUID.fromString(policyId);
//        } catch (IllegalArgumentException ex) {
//            throw new IllegalArgumentException("PolicyId must be a valid UUID string, received: " + policyId, ex);
//        }
//
//        var policyEntity = policyRepository.findByRuleId(policyId)
//                .orElseThrow(() -> new PolicyNotFoundException(
//                        "Policy with ruleId " + policyId + " not found for deletion."));
//
//        policyRepository.delete(policyEntity);
//    }
//
//}