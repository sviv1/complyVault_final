package com.complyvault.policy_engine.service;

import com.complyvault.policy_engine.config.NotificationConfigProperties;
import com.complyvault.policy_engine.model.CanonicalMessage;
import com.complyvault.policy_engine.model.Violation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.PublishRequest;
import software.amazon.awssdk.services.sns.model.PublishResponse;

import java.time.Instant;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class NotificationServiceTest {

    private SnsClient snsClient;
    private NotificationConfigProperties config;
    private NotificationService service;

    @BeforeEach
    void setup() {
        snsClient = mock(SnsClient.class);
        config = new NotificationConfigProperties();
        config.setEnabled(true);
        NotificationConfigProperties.Sns.Topic topic = new NotificationConfigProperties.Sns.Topic();
        topic.setArn("arn:aws:sns:us-east-1:123456789012:policy-alerts");
        NotificationConfigProperties.Sns sns = new NotificationConfigProperties.Sns();
        sns.setTopic(topic);
        config.setSns(sns);

        service = new NotificationService(snsClient, config);
    }

    @Test
    void sendPolicyFlaggedNotification_publishesToSns_whenEnabled() {
        when(snsClient.publish(any(PublishRequest.class)))
                .thenReturn(PublishResponse.builder().messageId("mid-1").build());

        CanonicalMessage msg = CanonicalMessage.builder()
                .messageId("m-1")
                .tenantId("t-1")
                .network("email")
                .sender("alice@example.com")
                .subject("Secret")
                .build();

        Violation v = Violation.builder()
                .messageId("m-1")
                .tenantId("t-1")
                .ruleId("R1")
                .field("subject")
                .description("desc")
                .detectedAt(Instant.now())
                .matchedSample("Secret")
                .build();

        CompletableFuture<Boolean> result = service.sendPolicyFlaggedNotification(msg, v);
        assertThat(result.join()).isTrue();

        ArgumentCaptor<PublishRequest> captor = ArgumentCaptor.forClass(PublishRequest.class);
        verify(snsClient).publish(captor.capture());
        assertThat(captor.getValue().topicArn()).isEqualTo("arn:aws:sns:us-east-1:123456789012:policy-alerts");
    }

    @Test
    void sendPolicyFlaggedNotification_returnsFalse_whenDisabled() {
        config.setEnabled(false);

        CanonicalMessage msg = CanonicalMessage.builder().messageId("m-1").tenantId("t-1").network("email").build();
        Violation v = Violation.builder().messageId("m-1").tenantId("t-1").ruleId("R1").detectedAt(Instant.now()).build();

        CompletableFuture<Boolean> done = service.sendPolicyFlaggedNotification(msg, v);
        assertThat(done.join()).isFalse();
        verify(snsClient, never()).publish(any(PublishRequest.class));
    }
}
