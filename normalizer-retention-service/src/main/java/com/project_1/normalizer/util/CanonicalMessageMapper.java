package com.project_1.normalizer.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.project_1.normalizer.model.CanonicalMessage;
import com.project_1.normalizer.normaliser_exceptions.ValidationException;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.*;

@Component
public class CanonicalMessageMapper {

    public CanonicalMessage map(JsonNode root) {
        if (root == null) throw new ValidationException("Payload is null");

        String network = root.path("network").asText(null);
        if (network == null && root.has("payload")) {
            JsonNode p = root.get("payload");
            if (p != null && p.isObject()) {
                network = p.path("network").asText(null);
            }
        }
        if (network == null) throw new ValidationException("Missing network");

        String messageId = root.path("messageId").asText(UUID.randomUUID().toString());
        String tenantId = root.path("tenantId").asText(null);

        // Many producers wrap actual fields under a 'payload' object. Read from it when present.
        JsonNode src = (root.has("payload") && root.get("payload").isObject()) ? root.get("payload") : root;

        // Network-specific handling
        List<String> recipients = new ArrayList<>();
        String sender;
        String body;
        String subject = null;
        String team = null;

        switch (network.toLowerCase(Locale.ROOT)) {
            case "email" -> {
                sender = src.path("from").asText(null);
                // Support both string and array for 'to'
                if (src.has("to")) {
                    JsonNode toNode = src.get("to");
                    if (toNode.isArray()) {
                        toNode.forEach(n -> {
                            if (n != null && !n.isNull()) {
                                String v = n.asText(null);
                                if (v != null && !v.isBlank()) recipients.add(v);
                            }
                        });
                    } else {
                        String v = toNode.asText(null);
                        if (v != null && !v.isBlank()) recipients.add(v);
                    }
                }
                subject = src.path("subject").asText(null);
                body = src.path("body").asText(null);
            }
            case "slack" -> {
                sender = src.path("user").asText(null);
                if (src.has("channel")) {
                    String v = src.get("channel").asText(null);
                    if (v != null && !v.isBlank()) recipients.add(v);
                }
                body = src.path("text").asText(null);
                team = src.path("team").asText(null);
            }
            case "teams" -> {
                sender = src.path("user").asText(null);
                if (src.has("room")) {
                    String v = src.get("room").asText(null);
                    if (v != null && !v.isBlank()) recipients.add(v);
                }
                body = src.path("text").asText(null);
                team = src.path("team").asText(null);
            }
            default -> throw new ValidationException("Unsupported network: " + network);
        }

        // Validate required fields
        if (sender == null) throw new ValidationException("Missing sender for network=" + network);

        return CanonicalMessage.builder()
                .messageId(messageId)
                .tenantId(tenantId)
                .network(network)
                .sender(sender)
                .timestamp(Instant.now())
                .subject(subject)
                .body(body)
                .recipients(recipients)
                .team(team)
                .rawFileRef(null)
                .build();
    }
}
