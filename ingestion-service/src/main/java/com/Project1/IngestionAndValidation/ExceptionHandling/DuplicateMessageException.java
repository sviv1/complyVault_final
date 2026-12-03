package com.Project1.IngestionAndValidation.ExceptionHandling;

public class DuplicateMessageException extends ApplicationException {
    private final String stableId;

    public DuplicateMessageException(String message, String stableId) {
        super(message, "DuplicateMessage");
        this.stableId = stableId;
    }

    public String getStableId() {
        return stableId;
    }
}
