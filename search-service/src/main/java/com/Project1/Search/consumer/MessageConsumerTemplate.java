package com.Project1.Search.consumer;

import com.Project1.Search.model.Message;
import com.Project1.Search.service.MessagePersistenceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public abstract class MessageConsumerTemplate {
    private final MessagePersistenceService messagePersistenceService;
    private final com.Project1.Search.service.DeadLetterProducer deadLetterProducer;

    public void consumeTemplate(String messageJson) {
        Message message = null;
        try {
            log.debug("Received message from Kafka: {}", messageJson);
            message = deserialize(messageJson);
            processMessage(message);
            messagePersistenceService.saveWithRetry(message);
            log.debug("Successfully processed message with ID: {}", message.getMessageId());
        } catch (Exception e) {
            log.error("Error processing message: {}", e.getMessage(), e);
            handleSaveFailure(message, messageJson, e);
        }
    }

    protected abstract Message deserialize(String messageJson) throws Exception;

    protected void processMessage(Message message) {
        // Additional processing can be added here if needed
        if (message != null) {
            log.debug("Processing message with ID: {}", message.getMessageId());
        }
    }

    // Fallback hook if processing/saving fails
    protected void handleSaveFailure(Message message, String originalJson, Exception e) {
        if (message != null) {
            log.error("Processing failed for message ID: {}", message.getMessageId(), e);
        } else {
            log.error("Processing failed for unknown message", e);
        }
        deadLetterProducer.publishRawFailure(originalJson, "Consumer processing failure", e);
    }
}
