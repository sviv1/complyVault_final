package com.Project1.Search.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeadLetterProducer {

    private final KafkaTemplate<String, String> kafkaTemplate;

    @Value("${search.kafka.dlt.topic:search-dlt}")
    private String dltTopic;

    public void publishRawFailure(String messageJson, String reason, Throwable e) {
        try {
            String payload = buildPayload(messageJson, reason, e);
            kafkaTemplate.send(dltTopic, payload);
            log.warn("Published failed message to DLT: {}", dltTopic);
        } catch (Exception ex) {
            log.error("Failed to publish to DLT: {}", ex.getMessage(), ex);
        }
    }

    public void publishPersistenceFailure(Object message, Throwable e) {
        try {
            String json = message == null ? null : String.valueOf(message);
            publishRawFailure(json, "Persistence failure after retries", e);
        } catch (Exception ex) {
            log.error("Failed to publish persistence failure to DLT: {}", ex.getMessage(), ex);
        }
    }

    private String buildPayload(String originalJson, String reason, Throwable e) {
        String base64 = originalJson == null ? null : Base64.getEncoder().encodeToString(originalJson.getBytes(StandardCharsets.UTF_8));
        String err = e == null ? "" : (e.getClass().getName() + ": " + e.getMessage());
        return "{\"reason\":\"" + escape(reason) + "\"," +
                "\"error\":\"" + escape(err) + "\"," +
                "\"originalBase64\":\"" + (base64 == null ? "" : base64) + "\"}";
    }

    private String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
