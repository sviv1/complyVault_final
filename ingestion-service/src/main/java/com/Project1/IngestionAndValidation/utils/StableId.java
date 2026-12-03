package com.Project1.IngestionAndValidation.utils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class StableId {

    private static final ObjectMapper M =
            new ObjectMapper().configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);

    // Generate deterministic stable ID for email
    public static String forEmail(JsonNode body) {
        ObjectNode n = M.createObjectNode();
        n.put("tenantId", body.path("tenantId").asText(""));
        n.put("network", "email");
        n.put("from", body.path("payload").path("from").asText("").trim().toLowerCase());
        n.put("subject", body.path("payload").path("subject").asText("").trim());
        n.put("body", body.path("payload").path("body").asText("").trim());
        n.put("sentAt", body.path("payload").path("sentAt").asText("").trim());

        // Process "to", "cc", "bcc" arrays deterministically
        ArrayNode toArr = n.putArray("to");
        extractAndSortArray(body, "to").forEach(toArr::add);

        ArrayNode ccArr = n.putArray("cc");
        extractAndSortArray(body, "cc").forEach(ccArr::add);

        ArrayNode bccArr = n.putArray("bcc");
        extractAndSortArray(body, "bcc").forEach(bccArr::add);

        return sha256(json(n));
    }

    // Generate deterministic stable ID for Slack
    public static String forSlack(JsonNode body) {
        ObjectNode n = M.createObjectNode();
        n.put("messageId", body.path("messageId").asText(""));
        n.put("tenantId", body.path("tenantId").asText(""));
        n.put("network", body.path("network").asText("slack"));
        n.put("user", body.path("user").asText(""));
        n.put("text", body.path("text").asText(""));
        n.put("timestamp", body.path("timestamp").asText(""));
        n.put("team", body.path("team").asText(""));
        n.put("channel", body.path("channel").asText(""));
        n.put("rawReference", body.path("rawReference").asText(""));
        return sha256(json(n));
    }

    // Extract array, normalize, sort
    private static List<String> extractAndSortArray(JsonNode body, String fieldName) {
        List<String> list = new ArrayList<>();
        JsonNode arrayNode = body.path("payload").path(fieldName);
        if (arrayNode.isArray()) {
            for (JsonNode n : arrayNode) {
                String val = n.asText("").trim().toLowerCase();
                if (!val.isEmpty()) list.add(val);
            }
            Collections.sort(list); // deterministic order
        }
        return list;
    }

    // Convert ObjectNode to JSON string
    private static String json(ObjectNode n) {
        try {
            return M.writeValueAsString(n);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }

    // Compute SHA-256 hash
    private static String sha256(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
