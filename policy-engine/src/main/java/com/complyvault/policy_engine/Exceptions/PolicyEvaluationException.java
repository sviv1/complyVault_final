package com.complyvault.policy_engine.Exceptions;

public class PolicyEvaluationException extends RuntimeException {
    private final String tenantId;

    public PolicyEvaluationException(String tenantId, String message, Throwable cause) {
        super(message, cause);
        this.tenantId = tenantId;
    }

    public String getTenantId() { return tenantId; }
}
