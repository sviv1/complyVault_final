
package com.Project1.IngestionAndValidation.Models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;

import java.util.Map;

@Getter
@JsonIgnoreProperties(ignoreUnknown = true)
public class SlackDTO extends BaseMessageDTO {

    private String messageId;
    private String network;
    private String user;
    private String text;
    private String timestamp;
    private String team;
    private String channel;
    private String rawReference;

    public void setMessageId(String messageId) { this.messageId = messageId; }

    public void setNetwork(String network) { this.network = network; }

    public void setUser(String user) { this.user = user; }

    public void setText(String text) { this.text = text; }

    public void setTimestamp(String timestamp) { this.timestamp = timestamp; }

    public void setTeam(String team) { this.team = team; }

    public void setChannel(String channel) { this.channel = channel; }

    public void setRawReference(String rawReference) { this.rawReference = rawReference; }

    private boolean isNotBlank(String field) {
        return field != null && !field.trim().isEmpty();
    }

    @Override
    public String toString() {
        return "SlackDTO{" +
                "tenantId='" + getTenantId() + '\'' +
                ", network='" + network + '\'' +
                ", messageId='" + messageId + '\'' +
                ", user='" + user + '\'' +
                ", text='" + text + '\'' +
                ", timestamp='" + timestamp + '\'' +
                ", team='" + team + '\'' +
                ", channel='" + channel + '\'' +
                ", rawReference='" + rawReference + '\'' +
                '}';
    }
}