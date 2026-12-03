package com.complyvault.policy_engine.service;

import com.complyvault.policy_engine.client.AuditClient;
import com.complyvault.policy_engine.db.ViolationEntity;
import com.complyvault.policy_engine.model.CanonicalMessage;
import com.complyvault.policy_engine.model.Violation;
import com.complyvault.policy_engine.model.policy.Policy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class PolicyEvaluatorTest {

    @Mock
    private PolicyLoader policyLoader;
    @Mock
    private ViolationService violationService;
    @Mock
    private AuditClient auditClient;
    @Mock
    private NotificationService notificationService;

    private PolicyEvaluator evaluator;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        evaluator = new PolicyEvaluator(policyLoader, violationService, auditClient, notificationService);
        // disable detailed audit for simpler assertions
        org.springframework.test.util.ReflectionTestUtils.setField(evaluator, "detailedAuditEnabled", false);
    }

    @Test
    void evaluate_shouldFlagViolation_whenRegexMatches_andPersistAndNotify() {
        // Arrange policy
        Policy policy = new Policy();
        policy.setRuleId("RULE-1");
        policy.setVersion(1);
        policy.setType(Policy.PolicyType.REGEX);
        policy.setField("subject");
        policy.setPattern("(?i)confidential");
        policy.setDescription("No confidential info");
        Policy.When when = new Policy.When();
        when.setNetworkEquals("email");
        policy.setWhen(when);

        when(policyLoader.getPolicies()).thenReturn(List.of(policy));

        CanonicalMessage msg = CanonicalMessage.builder()
                .messageId("m-1")
                .tenantId("t-1")
                .network("email")
                .sender("alice@example.com")
                .subject("This is CONFIDENTIAL")
                .body("...")
                .timestamp(Instant.now())
                .build();

        when(auditClient.logEventAsync(any())).thenReturn(CompletableFuture.completedFuture(true));
        when(notificationService.sendPolicyFlaggedNotification(any(), any()))
                .thenReturn(CompletableFuture.completedFuture(true));
        when(notificationService.sendBulkViolationNotification(any(), any()))
                .thenReturn(CompletableFuture.completedFuture(true));

        // Act
        List<Violation> violations = evaluator.evaluate(msg);

        // Assert
        assertThat(violations).hasSize(1);
        Violation v = violations.get(0);
        assertThat(v.getRuleId()).isEqualTo("RULE-1");
        assertThat(v.getField()).isEqualTo("subject");
        assertThat(v.getTenantId()).isEqualTo("t-1");
        assertThat(v.getMessageId()).isEqualTo("m-1");

        // persisted
        ArgumentCaptor<List<ViolationEntity>> captor = ArgumentCaptor.forClass(List.class);
        verify(violationService, times(1)).saveAll(captor.capture());
        List<ViolationEntity> saved = captor.getValue();
        assertThat(saved).hasSize(1);
        assertThat(saved.get(0).getRuleId()).isEqualTo("RULE-1");
        assertThat(saved.get(0).getNetwork()).isEqualTo("email");

        // notification sent
        verify(notificationService, times(1)).sendPolicyFlaggedNotification(any(), any());
    }

    @Test
    void evaluate_shouldSkip_whenNetworkDoesNotMatch() {
        Policy policy = new Policy();
        policy.setRuleId("RULE-2");
        policy.setVersion(1);
        policy.setType(Policy.PolicyType.REGEX);
        policy.setField("subject");
        policy.setPattern("error");
        Policy.When when = new Policy.When();
        when.setNetworkEquals("email");
        policy.setWhen(when);

        when(policyLoader.getPolicies()).thenReturn(List.of(policy));

        CanonicalMessage msg = CanonicalMessage.builder()
                .messageId("m-2")
                .tenantId("t-1")
                .network("slack")
                .subject("error present")
                .build();

        when(auditClient.logEventAsync(any())).thenReturn(CompletableFuture.completedFuture(true));

        List<Violation> violations = evaluator.evaluate(msg);

        assertThat(violations).isEmpty();
        verify(violationService, never()).saveAll(any());
        verify(notificationService, never()).sendPolicyFlaggedNotification(any(), any());
    }

    @Test
    void evaluate_shouldReturnEmpty_whenNoPolicies() {
        when(policyLoader.getPolicies()).thenReturn(new ArrayList<>());
        CanonicalMessage msg = CanonicalMessage.builder()
                .messageId("m-3")
                .tenantId("t-1")
                .network("email")
                .subject("hello")
                .build();
        when(auditClient.logEventAsync(any())).thenReturn(CompletableFuture.completedFuture(true));

        List<Violation> violations = evaluator.evaluate(msg);
        assertThat(violations).isEmpty();
        verify(violationService, never()).saveAll(any());
    }
}
