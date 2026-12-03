package com.complyvault.policy_engine.service;

import com.complyvault.policy_engine.Mapper.ViolationMapper;
import com.complyvault.policy_engine.db.ViolationEntity;
import com.complyvault.policy_engine.db.ViolationRepository;
import com.complyvault.policy_engine.Exceptions.ViolationNotFoundException;
import com.complyvault.policy_engine.model.Violation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ViolationService {

    private final ViolationRepository violationRepository;
    private final ViolationMapper violationMapper;

    /** Persist all incoming violations. */
    @Transactional
    public void saveAll(List<ViolationEntity> violations) {
        log.info("Persisting {} violation(s) to DB", violations.size());
        try {
            violationRepository.saveAll(violations);
            log.debug("Saved violation entities: {}", violations);
        } catch (Exception ex) {
            log.error("Failed to persist violations: {}", ex.getMessage(), ex);
            throw ex;
        }
    }

    /** Get violations by ruleId + tenant. */
    public List<Violation> findByRule(String tenantId, String ruleId) {
        log.debug("Fetching violations for tenantId={} ruleId={}", tenantId, ruleId);
        var list = violationRepository.findByTenantIdAndRuleId(tenantId, ruleId).stream()
                .map(violationMapper::toDto)
                .collect(Collectors.toList());
        log.info("Found {} violation(s) for ruleId={}", list.size(), ruleId);
        return list;
    }

    /** Get violations by network + tenant. */
    public List<Violation> findByNetwork(String tenantId, String network) {
        log.debug("Fetching violations for tenantId={} network={}", tenantId, network);
        var list = violationRepository.findByTenantIdAndNetworkIgnoreCase(tenantId, network).stream()
                .map(violationMapper::toDto)
                .collect(Collectors.toList());
        log.info("Found {} violation(s) for network={}", list.size(), network);
        return list;
    }

    /** Get violations by messageId + tenant. */
    public List<Violation> findByMessageId(String tenantId, String messageId) {
        log.debug("Fetching violations for tenantId={} messageId={}", tenantId, messageId);
        var list = violationRepository.findByTenantIdAndMessageId(tenantId, messageId).stream()
                .map(violationMapper::toDto)
                .collect(Collectors.toList());
        log.info("Found {} violation(s) for messageId={}", list.size(), messageId);
        return list;
    }

    /** List violations (optionally filter by status) + tenant. */
    public List<Violation> list(String tenantId, String statusOpt) {
        log.debug("Listing violations for tenantId={} with status={}", tenantId, statusOpt);
        List<ViolationEntity> rows;
        if (statusOpt == null || statusOpt.isBlank()) {
            rows = violationRepository.findByTenantId(tenantId);
        } else {
            rows = violationRepository.findByTenantIdAndStatus(
                    tenantId,
                    ViolationEntity.Status.valueOf(statusOpt.toUpperCase())
            );
        }
        log.info("Returning {} violation(s) for tenantId={}", rows.size(), tenantId);
        return rows.stream()
                .map(violationMapper::toDto)
                .collect(Collectors.toList());
    }

    /** Get all violations for a tenant (no extra filters). */
    public List<Violation> findByTenant(String tenantId) {
        log.debug("Fetching all violations for tenantId={}", tenantId);
        var list = violationRepository.findByTenantId(tenantId).stream()
                .map(violationMapper::toDto)
                .collect(Collectors.toList());
        log.info("Found {} violation(s) for tenantId={}", list.size(), tenantId);
        return list;
    }

    /** Mark one violation as reviewed. */
    @Transactional
    public Violation markAsReviewed(String tenantId, UUID id) {
        log.info("Marking violation id={} for tenantId={} as REVIEWED", id, tenantId);
        ViolationEntity violation = violationRepository.findByTenantIdAndId(tenantId, id)
                .orElseThrow(() -> {
                    log.warn("Violation not found for tenantId={} id={}", tenantId, id);
                    return new ViolationNotFoundException(id);
                });

        violation.setStatus(ViolationEntity.Status.REVIEWED);
        ViolationEntity updated = violationRepository.save(violation);
        log.info("Violation id={} for tenantId={} marked as REVIEWED", id, tenantId);
        return violationMapper.toDto(updated);
    }
}































//package com.complyvault.policy_engine.service;
//
//import com.complyvault.policy_engine.Mapper.ViolationMapper;
//import com.complyvault.policy_engine.db.ViolationEntity;
//import com.complyvault.policy_engine.db.ViolationRepository;
//import com.complyvault.policy_engine.Exceptions.ViolationNotFoundException;
//import com.complyvault.policy_engine.model.Violation;
//import lombok.RequiredArgsConstructor;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
//
//import java.util.List;
//import java.util.UUID;
//import java.util.stream.Collectors;
//
//@Service
//@RequiredArgsConstructor
//public class ViolationService {
//
//    private final ViolationRepository violationRepository;
//    private final ViolationMapper violationMapper;
//
//    /** Persist all incoming violations. */
//    @Transactional
//    public void saveAll(List<ViolationEntity> violations) {
//        violationRepository.saveAll(violations);
//    }
//
//    /** Get violations by ruleId + tenant. */
//    public List<Violation> findByRule(String tenantId, String ruleId) {
//        return violationRepository.findByTenantIdAndRuleId(tenantId, ruleId).stream()
//                .map(violationMapper::toDto)
//                .collect(Collectors.toList());
//    }
//
//    /** Get violations by network + tenant. */
//    public List<Violation> findByNetwork(String tenantId, String network) {
//        return violationRepository.findByTenantIdAndNetworkIgnoreCase(tenantId, network).stream()
//                .map(violationMapper::toDto)
//                .collect(Collectors.toList());
//    }
//
//    /** Get violations by messageId + tenant. */
//    public List<Violation> findByMessageId(String tenantId, String messageId) {
//        return violationRepository.findByTenantIdAndMessageId(tenantId, messageId).stream()
//                .map(violationMapper::toDto)
//                .collect(Collectors.toList());
//    }
//
//    /** List violations (optionally filter by status) + tenant. */
//    public List<Violation> list(String tenantId, String statusOpt) {
//        List<ViolationEntity> rows;
//        if (statusOpt == null || statusOpt.isBlank()) {
//            rows = violationRepository.findByTenantId(tenantId);
//        } else {
//            rows = violationRepository.findByTenantIdAndStatus(
//                    tenantId,
//                    ViolationEntity.Status.valueOf(statusOpt.toUpperCase())
//            );
//        }
//        return rows.stream()
//                .map(violationMapper::toDto)
//                .collect(Collectors.toList());
//    }
//
//    /** Get all violations for a tenant (no extra filters). */
//    public List<Violation> findByTenant(String tenantId) {
//        return violationRepository.findByTenantId(tenantId).stream()
//                .map(violationMapper::toDto)
//                .collect(Collectors.toList());
//    }
//
//    /** Mark one violation as reviewed. */
//    @Transactional
//    public Violation markAsReviewed(String tenantId, UUID id) {
//        ViolationEntity violation = violationRepository.findByTenantIdAndId(tenantId, id)
//                .orElseThrow(() -> new ViolationNotFoundException(id));
//
//        violation.setStatus(ViolationEntity.Status.REVIEWED);
//        ViolationEntity updated = violationRepository.save(violation);
//        return violationMapper.toDto(updated);
//    }
//}
//
//
//
//
//
////package com.complyvault.policy_engine.service;
////
////import com.complyvault.policy_engine.Mapper.ViolationMapper;
////import com.complyvault.policy_engine.db.ViolationEntity;
////import com.complyvault.policy_engine.db.ViolationRepository;
////import com.complyvault.policy_engine.Exceptions.ViolationNotFoundException;
////import com.complyvault.policy_engine.model.Violation;
////import lombok.RequiredArgsConstructor;
////import org.springframework.stereotype.Service;
////
////import java.util.List;
////import java.util.UUID;
////import java.util.stream.Collectors;
////
////@Service
////@RequiredArgsConstructor
////public class ViolationService {
////
////    private final ViolationRepository violationRepository;
////    private final ViolationMapper violationMapper; // Assuming this is a Spring component
////
////    /**
////     * Saves a list of violations to the database.
////     * The method handles the mapping from DTOs to Entities.
////     */
////    public void saveAll(List<ViolationEntity> violations) {
////        List<ViolationEntity> violationEntities = violations.stream()
////                .collect(Collectors.toList());
////        violationRepository.saveAll(violationEntities);
////    }
////
//////    public void saveAll(List<ViolationEntity> violations) {
//////        List<ViolationEntity> violationEntities = violations.stream()
//////                .map(violationMapper::toEntity)
//////                .collect(Collectors.toList());
//////        violationRepository.saveAll(violationEntities);
//////    }
////
////    /**
////     * Retrieves a list of violations by rule ID.
////     */
////    public List<Violation> findByRule(String ruleId) {
////        return violationRepository.findByRuleId(ruleId).stream()
////                .map(violationMapper::toDto)
////                .collect(Collectors.toList());
////    }
////
////    /**
////     * Retrieves a list of violations by network.
////     */
////    public List<Violation> findByNetwork(String network) {
////        return violationRepository.findByNetworkIgnoreCase(network).stream()
////                .map(violationMapper::toDto)
////                .collect(Collectors.toList());
////    }
////
////    /**
////     * Retrieves a list of violations by message ID.
////     */
////    public List<Violation> findByMessageId(String messageId) {
////        return violationRepository.findByMessageId(messageId).stream()
////                .map(violationMapper::toDto)
////                .collect(Collectors.toList());
////    }
////
////    /**
////     * Retrieves a list of all violations, optionally filtered by status.
////     * The filtering logic is kept simple.
////     */
////    public List<Violation> list(String statusOpt) {
////        List<ViolationEntity> rows;
////        if (statusOpt == null || statusOpt.isBlank()) {
////            rows = violationRepository.findAll();
////        } else {
////            rows = violationRepository.findByStatus(ViolationEntity.Status.valueOf(statusOpt.toUpperCase()));
////        }
////        return rows.stream()
////                .map(violationMapper::toDto)
////                .collect(Collectors.toList());
////    }
////
////    /**
////     * Marks a specific violation as reviewed.
////     * Throws a specific exception if the violation is not found.
////     */
////    public Violation markAsReviewed(UUID id) {
////        ViolationEntity violation = violationRepository.findById(id)
////                .orElseThrow(() -> new ViolationNotFoundException(UUID.fromString("Violation not found with ID: " + id)));
////
////        violation.setStatus(ViolationEntity.Status.REVIEWED);
////        ViolationEntity updatedEntity = violationRepository.save(violation);
////
////        return violationMapper.toDto(updatedEntity);
////    }
////
////}
//
