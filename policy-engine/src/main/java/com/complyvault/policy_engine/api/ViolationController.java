package com.complyvault.policy_engine.api;

import com.complyvault.policy_engine.model.Violation;
import com.complyvault.policy_engine.service.ViolationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST API for working with violations.
 * Every request is explicitly scoped to a tenant.
 * (This prevents data leaks across tenants.)
 */
@RestController
@RequestMapping("/api/violations")
@RequiredArgsConstructor
public class ViolationController {

    private final ViolationService service;

    /**
     * Get ALL violations for a given tenant (optionally filter by status).
     * Example: GET /api/violations/tenant/abc123?status=FLAGGED
     */
    @GetMapping("/tenant/{tenantId}")
    public List<Violation> listForTenant(
            @PathVariable String tenantId,
            @RequestParam(required = false) String status) {
        return service.list(tenantId, status); // updated service method
    }

    /**
     * Get all violations for a specific rule under a tenant.
     */
    @GetMapping("/tenant/{tenantId}/rule/{ruleId}")
    public List<Violation> byRule(
            @PathVariable String tenantId,
            @PathVariable String ruleId) {
        return service.findByRule(tenantId, ruleId);
    }

    /**
     * Get all violations for a specific network under a tenant.
     */
    @GetMapping("/tenant/{tenantId}/network/{network}")
    public List<Violation> byNetwork(
            @PathVariable String tenantId,
            @PathVariable String network) {
        return service.findByNetwork(tenantId, network);
    }

    /**
     * Get all violations for a specific message under a tenant.
     */
    @GetMapping("/tenant/{tenantId}/message/{messageId}")
    public List<Violation> byMessage(
            @PathVariable String tenantId,
            @PathVariable String messageId) {
        return service.findByMessageId(tenantId, messageId);
    }

    /**
     * Mark a violation as reviewed.
     * Example: POST /api/violations/tenant/abc123/123e4567-e89b-12d3-a456-426614174000/review
     */
    @PostMapping("/tenant/{tenantId}/{id}/review")
    public Violation review(
            @PathVariable String tenantId,
            @PathVariable UUID id) {
        return service.markAsReviewed(tenantId, id);
    }
}




//package com.complyvault.policy_engine.api;
//
//import com.complyvault.policy_engine.db.ViolationEntity;
//import com.complyvault.policy_engine.model.Violation;
//import com.complyvault.policy_engine.service.ViolationService;
//import lombok.RequiredArgsConstructor;
//import org.springframework.web.bind.annotation.*;
//
//import java.util.List;
//import java.util.UUID;
//
//@RestController
//@RequestMapping("/api/violations")
//@RequiredArgsConstructor
//public class ViolationController {
//
//    private final ViolationService service;
//
//
//
//    @GetMapping("/rule/{ruleId}")
//    public List<Violation> byRule(@PathVariable String ruleId) {
//        return service.findByRule(ruleId);
//    }
//
//    @GetMapping("/network/{network}")
//    public List<Violation> byNetwork(@PathVariable String network) {
//        return service.findByNetwork(network);
//    }
//
//    @GetMapping("/message/{messageId}")
//    public List<Violation> byMessage(@PathVariable String messageId) {
//        return service.findByMessageId(messageId);
//    }
//
//    @GetMapping()
//    public List<Violation> list(@RequestParam(required = false) String status) {
//        return service.list(status); // your method already handles null/blank
//    }
//
//    @PostMapping("/{id}/review")
//    public Violation review(@PathVariable UUID id) {
//        return service.markAsReviewed(id); // returns updated DTO
//    }
//}
//
