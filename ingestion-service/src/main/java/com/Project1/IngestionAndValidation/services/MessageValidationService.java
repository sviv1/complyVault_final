package com.Project1.IngestionAndValidation.services;

import com.Project1.IngestionAndValidation.ExceptionHandling.DuplicateMessageException;
import com.Project1.IngestionAndValidation.ExceptionHandling.InvalidMessageException;
import com.Project1.IngestionAndValidation.ExceptionHandling.MessageSerializationException;
import com.Project1.IngestionAndValidation.Validation.MessageValidator;
import com.Project1.IngestionAndValidation.Validation.ValidatorRegistry;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class MessageValidationService {

    private static final Logger log = LoggerFactory.getLogger(MessageValidationService.class);

    private final ValidatorRegistry validatorRegistry;
    private final AuditService auditService;
    private final DuplicateCheckService duplicateCheckService;
    private final MessageProducerService messageProducerService;
    private final ObjectMapper objectMapper;
    private final ConcurrentMap<String, Boolean> messageIdCache = new ConcurrentHashMap<>();

    public MessageValidationService(ValidatorRegistry validatorRegistry,
                                    AuditService auditService,
                                    DuplicateCheckService duplicateCheckService,
                                    MessageProducerService messageProducerService,
                                    ObjectMapper objectMapper) {
        this.validatorRegistry = validatorRegistry;
        this.auditService = auditService;
        this.duplicateCheckService = duplicateCheckService;
        this.messageProducerService = messageProducerService;
        this.objectMapper = objectMapper;
    }

    public String processIncoming(String payload) {
        if (payload == null || payload.trim().isEmpty()) {
            throw new InvalidMessageException("Payload is empty or null");
        }

        JsonNode root;
        try {
            root = objectMapper.readTree(payload);
        } catch (JsonProcessingException e) {
            throw new InvalidMessageException("Invalid JSON format: " + e.getMessage());
        }

        String network = root.path("network").asText().trim().toLowerCase();
        if (network.isEmpty()) throw new InvalidMessageException("Missing required field: network");

        String tenantIdFromPayload = root.path("tenantId").asText("UNKNOWN");
        JsonNode actualPayload = root;
        List<String> requiredFields;
        Set<String> allowedFields;

        switch (network) {
            case "email":
                if (!root.has("payload")) throw new InvalidMessageException("Missing payload object for email");
                actualPayload = root.get("payload");
                requiredFields = List.of("from", "to", "subject", "body", "sentAt");
                allowedFields = Set.of("from", "to", "subject", "body", "sentAt", "cc", "bcc");
                break;
            case "slack":
                requiredFields = List.of("messageId", "network", "tenantId", "user", "text", "team", "timestamp", "channel", "rawReference");
                allowedFields = Set.of("messageId", "tenantId", "network", "user", "text", "timestamp", "team", "channel", "rawReference");
                break;
            default:
                throw new InvalidMessageException("Unsupported network type: " + network);
        }

        // Validate required fields
        List<String> missingFields = new ArrayList<>();
        for (String field : requiredFields) {
            JsonNode fieldNode = actualPayload.get(field);
            if (isEmptyField(fieldNode)) missingFields.add(field);
        }
        if (!missingFields.isEmpty())
            throw new InvalidMessageException("Missing required field(s): " + String.join(", ", missingFields));

        // Reject unexpected fields
        List<String> unexpectedFields = new ArrayList<>();
        actualPayload.fieldNames().forEachRemaining(field -> {
            if (!allowedFields.contains(field)) unexpectedFields.add(field);
        });
        if (!unexpectedFields.isEmpty())
            throw new InvalidMessageException("Unexpected field(s) found: " + String.join(", ", unexpectedFields));

        // Generate stable ID
        String stableId = generateStableId(root, network);

        // Audit message received
        auditService.logMessageReceived(tenantIdFromPayload, stableId, network, payload.length());

        try {
            // Schema validation
            MessageValidator validator = validatorRegistry.getValidator(network);
            validator.validate(payload);
            auditService.logValidationPassed(tenantIdFromPayload, stableId, network, validator.getClass().getSimpleName());

            // Duplicate check
            if (duplicateCheckService.isDuplicate(stableId, tenantIdFromPayload)) {
                auditService.logDuplicateMessage(tenantIdFromPayload, stableId, network);
                throw new DuplicateMessageException("Duplicate message detected.", stableId);
            } else {
                duplicateCheckService.markAsProcessed(stableId, tenantIdFromPayload, network);
                auditService.logUniqueMessage(tenantIdFromPayload, stableId, network);
            }

            // Inject stableMessageId
            if (actualPayload instanceof ObjectNode objectNode) objectNode.put("stableMessageId", stableId);

            // Audit ingestion success
            auditService.logIngestionSuccess(tenantIdFromPayload, stableId, network);

            // Forward message to Kafka ensuring top-level messageId/tenantId for consumer consistency
            ObjectNode toSend;
            if ("email".equals(network)) {
                // Wrap email payload into an envelope with required top-level fields
                ObjectNode envelope = objectMapper.createObjectNode();
                envelope.put("messageId", stableId);              // Use stableId as messageId for email
                envelope.put("tenantId", tenantIdFromPayload);
                envelope.put("network", network);
                envelope.set("payload", (ObjectNode) actualPayload);
                toSend = envelope;
            } else {
                // For Slack, keep original root object, but add stableMessageId for traceability
                if (root instanceof ObjectNode rootObj) {
                    rootObj.put("stableMessageId", stableId);
                }
                toSend = (ObjectNode) root;
            }

            messageProducerService.produceMessage(toSend);

            log.info("✅ Message validated and forwarded. tenantId={}, network={}, stableId={}", tenantIdFromPayload, network, stableId);
            return "Message validated successfully. ID=" + stableId;

        } catch (DuplicateMessageException e) {
            throw e;
        } catch (Exception e) {
            auditService.logProcessingError(tenantIdFromPayload, stableId, network, e.getMessage());
            throw new MessageSerializationException("Unexpected error while processing message", e);
        }
    }

    private boolean isEmptyField(JsonNode node) {
        if (node == null || node.isNull()) return true;
        if (node.isTextual()) return node.asText().trim().isEmpty();
        return node.isArray() && node.size() == 0 || node.isObject() && node.size() == 0;
    }

    private String generateStableId(JsonNode root, String network) {
        if ("email".equals(network)) {
            JsonNode p = root.get("payload");
            String from = p.path("from").asText().trim().toLowerCase();
            String subject = p.path("subject").asText().trim();
            String body = p.path("body").asText().trim();
            String sentAt = p.path("sentAt").asText().trim();

            List<String> toList = new ArrayList<>();
            if (p.has("to") && p.get("to").isArray()) {
                for (JsonNode n : p.get("to")) toList.add(n.asText().trim().toLowerCase());
                Collections.sort(toList);
            }
            return from + "|" + String.join(",", toList) + "|" + subject + "|" + body + "|" + sentAt;
        } else {
            String messageId = root.path("messageId").asText().trim();
            String tenantId = root.path("tenantId").asText().trim();
            String user = root.path("user").asText().trim();
            String text = root.path("text").asText().trim();
            String channel = root.path("channel").asText().trim();
            String timestamp = root.path("timestamp").asText().trim();
            String team = root.path("team").asText().trim();
            String rawReference = root.path("rawReference").asText().trim();

            String key = messageId + "|" + tenantId + "|" + network + "|" + user + "|" +
                    text + "|" + channel + "|" + timestamp + "|" + team + "|" + rawReference;

            return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)).toString();
        }
    }
}
