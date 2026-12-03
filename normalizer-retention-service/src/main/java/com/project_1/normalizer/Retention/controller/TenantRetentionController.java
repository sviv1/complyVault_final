package com.project_1.normalizer.Retention.controller;

import com.project_1.normalizer.Retention.model.RetentionPolicy;
import com.project_1.normalizer.Retention.service.RetentionPolicyService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.server.mvc.WebMvcLinkBuilder;

import java.time.Instant;

@RestController
@RequestMapping("/api/retention")
@RequiredArgsConstructor
public class TenantRetentionController {

    private final RetentionPolicyService service;

    /** Upsert tenant-wide retention days via POST (kept for backward compatibility) */
    @PostMapping("/{tenantId}")
    public ResponseEntity<EntityModel<PolicyResponse>> setRetention(
            @PathVariable String tenantId,
            @Valid @RequestBody RetentionRequest request
    ) {
        RetentionPolicy saved = service.upsert(tenantId, request.getRetentionDays());
        PolicyResponse body = new PolicyResponse(
                saved.getTenantId(),
                saved.getRetentionPeriodDays(),
                "Retention policy upserted successfully",
                Instant.now().toString()
        );
        Link get = WebMvcLinkBuilder.linkTo(WebMvcLinkBuilder.methodOn(TenantRetentionController.class)
                .getRetention(tenantId)).withRel("get");
        Link delete = WebMvcLinkBuilder.linkTo(WebMvcLinkBuilder.methodOn(TenantRetentionController.class)
                .deleteRetention(tenantId)).withRel("delete");
        return ResponseEntity.ok(EntityModel.of(body, get, delete));
    }

    /** Upsert tenant-wide retention days via PUT and return message */
    @PutMapping("/{tenantId}")
    public ResponseEntity<EntityModel<PolicyResponse>> putRetention(
            @PathVariable String tenantId,
            @Valid @RequestBody RetentionRequest request
    ) {
        RetentionPolicy saved = service.upsert(tenantId, request.getRetentionDays());
        PolicyResponse body = new PolicyResponse(
                saved.getTenantId(),
                saved.getRetentionPeriodDays(),
                "Retention policy upserted successfully",
                Instant.now().toString()
        );
        Link get = WebMvcLinkBuilder.linkTo(WebMvcLinkBuilder.methodOn(TenantRetentionController.class)
                .getRetention(tenantId)).withRel("get");
        Link delete = WebMvcLinkBuilder.linkTo(WebMvcLinkBuilder.methodOn(TenantRetentionController.class)
                .deleteRetention(tenantId)).withRel("delete");
        return ResponseEntity.ok(EntityModel.of(body, get, delete));
    }

    /** Get tenant-wide retention policy */
    @GetMapping("/{tenantId}")
    public ResponseEntity<EntityModel<PolicyResponse>> getRetention(@PathVariable String tenantId) {
        RetentionPolicy policy = service.get(tenantId);
        PolicyResponse body = new PolicyResponse(
                policy.getTenantId(),
                policy.getRetentionPeriodDays(),
                "Retention policy fetched successfully",
                Instant.now().toString()
        );
        Link update = WebMvcLinkBuilder.linkTo(WebMvcLinkBuilder.methodOn(TenantRetentionController.class)
                .putRetention(tenantId, null)).withRel("update");
        Link delete = WebMvcLinkBuilder.linkTo(WebMvcLinkBuilder.methodOn(TenantRetentionController.class)
                .deleteRetention(tenantId)).withRel("delete");
        return ResponseEntity.ok(EntityModel.of(body, update, delete));
    }

    /** Optional: delete tenant policy (resets to no policy) */
    @DeleteMapping("/{tenantId}")
    public ResponseEntity<EntityModel<OperationResponse>> deleteRetention(@PathVariable String tenantId) {
        service.delete(tenantId);

        OperationResponse body = new OperationResponse(
                tenantId,
                "Retention policy deleted successfully",
                Instant.now().toString()
        );

        Link self = WebMvcLinkBuilder.linkTo(WebMvcLinkBuilder.methodOn(TenantRetentionController.class)
                .getRetention(tenantId)).withRel("get");
        Link update = WebMvcLinkBuilder.linkTo(WebMvcLinkBuilder.methodOn(TenantRetentionController.class)
                .putRetention(tenantId, null)).withRel("update");

        return ResponseEntity.ok(EntityModel.of(body, self, update));
    }

    @Data
    public static class RetentionRequest {
        @NotNull(message = "retentionDays is required")
        @Min(value = 1, message = "retentionDays must be at least 1")
        private Integer retentionDays;
    }

    @Data
    public static class OperationResponse {
        private final String tenantId;
        private final String message;
        private final String timestamp;
    }

    @Data
    public static class PolicyResponse {
        private final String tenantId;
        private final Integer retentionDays;
        private final String message;
        private final String timestamp;
    }
}
