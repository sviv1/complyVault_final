
package com.Project1.IngestionAndValidation.Models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public class EmailDTO extends BaseMessageDTO {

    private String network;
    private Payload payload;

    public String getNetwork() { return network; }
    public void setNetwork(String network) { this.network = network; }

    public Payload getPayload() { return payload; }
    public void setPayload(Payload payload) { this.payload = payload; }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Payload {
        private String from;
        private List<String> to;
        private String subject;
        private String body;
        private String sentAt;

        public String getFrom() { return from; }
        public void setFrom(String from) { this.from = from; }

        public List<String> getTo() { return to; }
        public void setTo(List<String> to) { this.to = to; }

        public String getSubject() { return subject; }
        public void setSubject(String subject) { this.subject = subject; }

        public String getBody() { return body; }
        public void setBody(String body) { this.body = body; }

        public String getSentAt() { return sentAt; }
        public void setSentAt(String sentAt) { this.sentAt = sentAt; }
    }

    private boolean isNotBlank(String field) {
        return field != null && !field.trim().isEmpty();
    }

    @Override
    public String toString() {
        return "EmailDTO{" +
                "tenantId='" + getTenantId() + '\'' +
                ", network='" + network + '\'' +
                ", payload={from='" + (payload != null ? payload.getFrom() : null) + '\'' +
                ", to=" + (payload != null ? payload.getTo() : null) +
                ", subject='" + (payload != null ? payload.getSubject() : null) + '\'' +
                ", body='" + (payload != null ? payload.getBody() : null) + '\'' +
                ", sentAt='" + (payload != null ? payload.getSentAt() : null) + '\'' +
                "}}";
    }
}

//This class represents an Email message object in your system. It:
//
//Holds tenant + dedup info from BaseMessageDTO.
//
//Stores email-specific details inside a nested Payload.
//
//Is JSON-friendly (ignores unknown fields).
//
//Provides a clean toString() for debugging.