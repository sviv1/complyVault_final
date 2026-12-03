package com.project_1.normalizer.normaliser_exceptions;

public class RetentionPolicyNotFoundException extends RuntimeException {
    private final String tenantId;

    public RetentionPolicyNotFoundException(String tenantId) {
        super("Retention policy not found for tenant: " + tenantId);
        this.tenantId = tenantId;
    }

    public String getTenantId() { return tenantId; }
}
