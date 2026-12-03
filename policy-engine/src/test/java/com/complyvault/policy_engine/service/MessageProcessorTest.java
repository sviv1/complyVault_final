package com.complyvault.policy_engine.service;

import com.complyvault.policy_engine.model.CanonicalMessage;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class MessageProcessorTest {

    private ObjectMapper mapper;
    private PolicyEvaluator evaluator;
    private AuditService auditService;

    private MessageProcessor processor;

    @BeforeEach
    void setup() {
        mapper = new ObjectMapper();
        evaluator = mock(PolicyEvaluator.class);
        auditService = mock(AuditService.class);
        processor = new MessageProcessor(mapper, evaluator, auditService);
    }

    @Test
    void processMessage_validJson_triggersEvaluationAndAudits() {
        // given
        CanonicalMessage msg = CanonicalMessage.builder()
                .messageId("m-100")
                .tenantId("tenant-1")
                .network("email")
                .subject("hello")
                .build();
        String json;
        try {
            json = mapper.writeValueAsString(msg);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        ConsumerRecord<String, String> record = new ConsumerRecord<>("topicX", 0, 123L, "m-100", json);

        // when
        processor.processMessage(record);

        // then
        verify(evaluator, times(1)).evaluate(any(CanonicalMessage.class));
        verify(auditService, atLeastOnce()).log(any());
    }

    @Test
    void processMessage_invalidJson_auditsFailure() {
        ConsumerRecord<String, String> record = new ConsumerRecord<>("topicX", 0, 1L, "key-1", "{invalid-json}");

        processor.processMessage(record);

        // should not call evaluator
        verify(evaluator, never()).evaluate(any());
        // but should audit at least once for failure
        verify(auditService, atLeastOnce()).log(any());
    }
}
