package com.Project1.Search.mapper;

import com.Project1.Search.model.Message;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
public class JacksonMessageMapper implements MessageMapper {
    private final ObjectMapper objectMapper;

    public JacksonMessageMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public Message mapToMessage(String messageJson) throws Exception {
        try {
            log.debug("Processing message: {}", messageJson);
            JsonNode rootNode = objectMapper.readTree(messageJson);

            // Path 1: Already canonical (matches Message fields)
            if (!rootNode.has("payload")) {
                try {
                    Message canonical = objectMapper.treeToValue(rootNode, Message.class);
                    if (canonical.getMessageId() == null) {
                        canonical.setMessageId(UUID.randomUUID().toString());
                    }
                    return canonical;
                } catch (Exception ex) {
                    log.debug("Failed canonical mapping, falling back to payload mapping: {}", ex.getMessage());
                }
            }

            // Path 2: Pre-normalized with nested payload
            JsonNode payloadNode = rootNode.path("payload");
            if (payloadNode.isMissingNode()) {
                throw new IllegalArgumentException("Missing required field: payload");
            }

            String tenantId = getTextOrThrow(rootNode, "tenantId");
            String network = getTextOrThrow(rootNode, "network");
            String from = getTextOrThrow(payloadNode, "from");

            // 'to' can be an array or a single string
            List<String> recipients = new ArrayList<>();
            JsonNode toNode = payloadNode.path("to");
            if (toNode.isMissingNode()) {
                throw new IllegalArgumentException("Missing or empty required field: to");
            }
            if (toNode.isArray()) {
                for (JsonNode n : toNode) {
                    String val = n.asText(null);
                    if (val != null && !val.isEmpty()) {
                        recipients.add(val);
                    }
                }
            } else {
                String single = toNode.asText(null);
                if (single != null && !single.isEmpty()) {
                    recipients.add(single);
                }
            }
            if (recipients.isEmpty()) {
                throw new IllegalArgumentException("Recipients list is empty");
            }

            String subject = payloadNode.path("subject").asText(null);
            String body = payloadNode.path("body").asText(null);
            String sentAtStr = getTextOrThrow(payloadNode, "sentAt");

            // Convert sentAt string to Instant
            Instant timestamp;
            try {
                timestamp = Instant.parse(sentAtStr);
            } catch (DateTimeParseException e) {
                log.error("Invalid date format in sentAt: {}", sentAtStr, e);
                throw new IllegalArgumentException("Invalid date format in sentAt. Expected ISO-8601 format", e);
            }

            // Create and populate Message object
            Message message = new Message();
            message.setMessageId(UUID.randomUUID().toString());
            message.setTenantId(tenantId);
            message.setNetwork(network);
            message.setSender(from);
            message.setTimestamp(timestamp);
            message.setSubject(subject);
            message.setBody(body);
            message.setRecipients(recipients);

            log.debug("Successfully mapped message with ID: {}", message.getMessageId());
            return message;

        } catch (Exception e) {
            log.error("Failed to deserialize message: {}", e.getMessage(), e);
            throw e;
        }
    }

    private String getTextOrThrow(JsonNode node, String fieldName) {
        JsonNode fieldNode = node.path(fieldName);
        if (fieldNode.isMissingNode() || fieldNode.asText().isEmpty()) {
            throw new IllegalArgumentException("Missing or empty required field: " + fieldName);
        }
        return fieldNode.asText();
    }
}