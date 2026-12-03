package com.project_1.normalizer.normaliser_exceptions;

public class InvalidRetentionDaysException extends RuntimeException {
    private final String tenantId;
    private final Integer days;

    public InvalidRetentionDaysException(String tenantId, Integer days) {
        super("retentionDays must be a positive integer");
        this.tenantId = tenantId;
        this.days = days;
    }

    public String getTenantId() { return tenantId; }
    public Integer getDays() { return days; }

    public static class TenantDataDeletionException extends RuntimeException {
        private final String tenantId;
        private final long dbDeleted;
        private final int fileDeleted;

        public TenantDataDeletionException(String tenantId, long dbDeleted, int fileDeleted, String message) {
            super(message);
            this.tenantId = tenantId;
            this.dbDeleted = dbDeleted;
            this.fileDeleted = fileDeleted;
        }

        public String getTenantId() { return tenantId; }
        public long getDbDeleted() { return dbDeleted; }
        public int getFileDeleted() { return fileDeleted; }
    }
}
