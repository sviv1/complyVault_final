package com.Project1.IngestionAndValidation.utils;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

public class MessageIdGenerator {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Generate a stable SHA-256 hash ID for a given JSON payload.
     */
    public static String generateId(JsonNode jsonNode) {
        try {
            // Convert JSON to canonical string (sorted keys etc. if needed)
            String canonicalJson = objectMapper.writeValueAsString(jsonNode);

            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(canonicalJson.getBytes(StandardCharsets.UTF_8));

            return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate message ID", e);
        }
    }

    /**
     * Overloaded version for raw string messages.
     */
    public static String generateId(String payload) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(payload.getBytes(StandardCharsets.UTF_8));

            return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate message ID", e);
        }
    }
}
