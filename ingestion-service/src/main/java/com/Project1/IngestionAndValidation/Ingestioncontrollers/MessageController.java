package com.Project1.IngestionAndValidation.Ingestioncontrollers;

import com.Project1.IngestionAndValidation.Models.UniqueId;
import com.Project1.IngestionAndValidation.services.DuplicateCheckService;
import com.Project1.IngestionAndValidation.services.MessageValidationService;
import com.Project1.IngestionAndValidation.services.MessageProducerService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/messages")
public class MessageController {

    private static final Logger log = LoggerFactory.getLogger("MessageLogger");

    private final MessageValidationService messageValidationService;
    private final DuplicateCheckService duplicateCheckService;
    private final ObjectMapper objectMapper;
    private final MessageProducerService messageProducerService;

    public MessageController(MessageValidationService messageValidationService,
                             DuplicateCheckService duplicateCheckService,
                             ObjectMapper objectMapper,
                             MessageProducerService messageProducerService) {
        this.messageValidationService = messageValidationService;
        this.duplicateCheckService = duplicateCheckService;
        this.objectMapper = objectMapper;
        this.messageProducerService = messageProducerService;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> ingestMessage(@RequestBody String payload) {
        log.debug("Incoming message received for processing...");

        // Extract tenant early for audit (default UNKNOWN)
        String tenantId = "UNKNOWN";
        try {
            JsonNode root = objectMapper.readTree(payload);
            tenantId = root.path("tenantId").asText("UNKNOWN");
        } catch (Exception ex) {
            log.warn("Could not extract tenantId from payload: {}", ex.getMessage());
        }

        // Process the message (includes schema validation + Kafka produce)
        String stableMessageId = messageValidationService.processIncoming(payload);

        // Build success response
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("status", "success");
        response.put("message", "Message processed successfully");
        response.put("stableMessageId", stableMessageId);

        Map<String, Object> links = new LinkedHashMap<>();
        links.put("tenant-messages", Map.of("href", "/api/messages/tenant/" + tenantId));
        response.put("_links", links);

        log.info("✅ Message processed successfully. stableMessageId={} tenantId={}", stableMessageId, tenantId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/tenant/{tenantId}")
    public ResponseEntity<Map<String, Object>> getTenantMessages(@PathVariable String tenantId) {
        log.debug("Fetching messages for tenant: {}", tenantId);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("status", "success");
        response.put("tenantId", tenantId);

        List<UniqueId> messages = duplicateCheckService.getMessagesByTenant(tenantId);
        List<Map<String, String>> messageList = new ArrayList<>();

        for (UniqueId m : messages) {
            messageList.add(Map.of(
                    "stableMessageId", m.getStableMessageId(),
                    "network", m.getNetwork()
            ));
        }

        response.put("messages", messageList);
        return ResponseEntity.ok(response);
    }
}
