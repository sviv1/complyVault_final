package com.Project1.Search.service;

import com.Project1.Search.model.Message;
import com.Project1.Search.repository.MessageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class MessagePersistenceService {
    private final MessageRepository messageRepository;
    private final DeadLetterProducer deadLetterProducer;

    @Retryable(
            value = {
                    DataAccessResourceFailureException.class,
                    co.elastic.clients.elasticsearch._types.ElasticsearchException.class,
                    co.elastic.clients.transport.TransportException.class,
                    java.net.ConnectException.class,
                    java.net.SocketTimeoutException.class
            },
            maxAttempts = 3,
            backoff = @Backoff(delay = 1000, multiplier = 2.0)
    )
    public void saveWithRetry(Message message) {
        log.debug("Attempting to save message: {}", message.getMessageId());

        // Save to Elasticsearch
        Message savedMessage = messageRepository.save(message);

        if (savedMessage == null || savedMessage.getId() == null) {
            throw new IllegalStateException("Failed to save message to Elasticsearch: No ID returned");
        }

        log.info("Successfully indexed message with ID: {}", savedMessage.getId());
    }

    @org.springframework.retry.annotation.Recover
    public void recover(Exception e, Message message) {
        log.error("Recovering after retries failed for message: {}", message != null ? message.getMessageId() : "null", e);
        deadLetterProducer.publishPersistenceFailure(message, e);
    }
}