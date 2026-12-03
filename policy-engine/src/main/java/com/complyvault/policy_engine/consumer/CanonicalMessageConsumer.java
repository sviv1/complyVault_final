package com.complyvault.policy_engine.consumer;

import com.complyvault.policy_engine.model.AuditLogs;
import com.complyvault.policy_engine.model.CanonicalMessage;
import com.complyvault.policy_engine.service.AuditService;
import com.complyvault.policy_engine.service.PolicyEvaluator;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Map;
import java.util.UUID;


import com.complyvault.policy_engine.service.MessageProcessor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class CanonicalMessageConsumer {

    private final MessageProcessor messageProcessor;
    //private final PolicyEvaluator evaluator;

    @KafkaListener(topics = "${app.topics.compliance}", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(ConsumerRecord<String, String> record) {
        log.info("Received message with key={} from topic={} partition={}",
                record.key(), record.topic(), record.partition());

        messageProcessor.processMessage(record);
    }
}