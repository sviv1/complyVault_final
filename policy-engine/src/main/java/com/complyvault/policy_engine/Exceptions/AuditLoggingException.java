package com.complyvault.policy_engine.Exceptions;

public class AuditLoggingException extends RuntimeException {
    private final String tenantId;

    public AuditLoggingException(String tenantId, String message, Throwable cause) {
        super(message, cause);
        this.tenantId = tenantId;
    }

    public String getTenantId() { return tenantId; }
}
