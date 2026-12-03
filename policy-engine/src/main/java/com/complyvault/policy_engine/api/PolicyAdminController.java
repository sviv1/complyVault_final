package com.complyvault.policy_engine.api;

import com.complyvault.policy_engine.model.policy.Policy;
import com.complyvault.policy_engine.service.PolicyService;
import com.complyvault.policy_engine.service.PolicyServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/policy")
@RequiredArgsConstructor
public class PolicyAdminController {

    private final PolicyServiceImpl policyService;

    // GET /api/policies
    @GetMapping
    public ResponseEntity<List<Policy>> listAllPolicies() {
        List<Policy> policies = policyService.listAll();
        return ResponseEntity.ok(policies);
    }

    // GET /api/policies/{policyId}
    @GetMapping("/{policyId}")
    public ResponseEntity<Policy> getPolicyById(@PathVariable String policyId) {
        Policy policy = policyService.findById(policyId);
        return ResponseEntity.ok(policy);
    }



    // POST /api/policies
    @PostMapping
    public ResponseEntity<Policy> createPolicy(@RequestBody Policy policy) {
        System.out.println("this is the input policy : "  + policy);
        Policy createdPolicy = policyService.create(policy);
        return new ResponseEntity<>(createdPolicy, HttpStatus.CREATED);
    }

    // PUT /api/policies/{policyId}
    @PutMapping("/{policyId}")
    public ResponseEntity<Policy> updatePolicy(@PathVariable String policyId, @RequestBody Policy policy) {
        Policy updatedPolicy = policyService.update(policyId, policy);
        return ResponseEntity.ok(updatedPolicy);
    }

    // PATCH /api/policies/{policyId}
    @PatchMapping("/{policyId}")
    public ResponseEntity<Void> setPolicyEnabledStatus(@PathVariable String policyId, @RequestParam boolean enabled) {
        policyService.setEnabled(policyId, enabled);
        return ResponseEntity.noContent().build();
    }

    // DELETE /api/policies/{policyId}
    @DeleteMapping("/{policyId}")
    public ResponseEntity<Void> deletePolicy(@PathVariable String policyId) {
        policyService.delete(policyId);
        return ResponseEntity.noContent().build();
    }
}
