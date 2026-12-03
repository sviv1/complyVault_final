package com.Project1.IngestionAndValidation.kafka;

import com.Project1.IngestionAndValidation.ExceptionHandling.MessageSerializationException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class MessageProducer {

    private static final Logger log = LoggerFactory.getLogger(MessageProducer.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public MessageProducer(KafkaTemplate<String, Object> kafkaTemplate, ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    public void sendMessage(ObjectNode message) {
        try {
            String jsonMessage = objectMapper.writeValueAsString(message);

            // Extract correlation identifiers for logging and keying
            String messageId = message.hasNonNull("messageId") ? message.get("messageId").asText() : null;
            String tenantId = message.hasNonNull("tenantId") ? message.get("tenantId").asText() : null;

            // Use messageId as Kafka key when available for better partitioning/correlation
            String key = (messageId != null && !messageId.isBlank()) ? messageId : null;

            // Send to Kafka
            if (key == null) {
                kafkaTemplate.send("normalizer-topic", jsonMessage);
            } else {
                kafkaTemplate.send("normalizer-topic", key, jsonMessage);
            }

            // Replace println with structured logging
            log.info(" Sent message to Kafka topic='normalizer-topic' messageId={} tenantId={}", messageId, tenantId);
        } catch (JsonProcessingException e) {
            throw new MessageSerializationException(
                    "Failed to serialize message for Kafka topic 'normalizer-topic'.",
                    e
            );
        }
    }
}

//This class is a producer service.
//
//It takes any Java object (raw email/slack message),
//
//converts it to JSON,
//
//sends it to Kafka topic normalizer-topic,
//
//and logs confirmation.
//
//If JSON conversion fails → throws an exception.