package com.Project1.IngestionAndValidation.Models;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "unique_ids")
public class UniqueId {

    @Id
    private String stableMessageId;
    private String tenantId;
    private String network;

    public UniqueId() {}

    public UniqueId(String stableMessageId, String tenantId, String network) {
        this.stableMessageId = stableMessageId;
        this.tenantId = tenantId;
        this.network = network;
    }

    public String getStableMessageId() {
        return stableMessageId;
    }

    public void setStableMessageId(String stableMessageId) {
        this.stableMessageId = stableMessageId;
    }

    public String getTenantId() {
        return tenantId;
    }

    public void setTenantId(String tenantId) {
        this.tenantId = tenantId;
    }

    public String getNetwork() {
        return network;
    }

    public void setNetwork(String network) {
        this.network = network;
    }
}
