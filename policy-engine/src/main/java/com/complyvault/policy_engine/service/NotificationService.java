package com.complyvault.policy_engine.service;

import com.complyvault.policy_engine.model.CanonicalMessage;
import com.complyvault.policy_engine.model.Violation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.PublishRequest;
import software.amazon.awssdk.services.sns.model.PublishResponse;
import software.amazon.awssdk.services.sns.model.SnsException;
import com.complyvault.policy_engine.config.NotificationConfigProperties;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final ObjectProvider<SnsClient> snsClientProvider;
    private final NotificationConfigProperties notificationConfig;

    /**
     * Send notification asynchronously when a policy is flagged
     */
    public CompletableFuture<Boolean> sendPolicyFlaggedNotification(
            CanonicalMessage message,
            Violation violation) {

        return CompletableFuture.supplyAsync(() -> {
            if (!notificationConfig.isEnabled()) {
                log.debug("Notifications are disabled, skipping SNS notification");
                return false;
            }
            SnsClient snsClient = snsClientProvider.getIfAvailable();
            if (snsClient == null) {
                log.warn("SNS client not available; skipping notification. Check AWS config or set notification.enabled=false for local runs.");
                return false;
            }

            try {
                String subject = buildNotificationSubject(violation);
                String messageBody = buildNotificationMessage(message, violation);

                PublishRequest request = PublishRequest.builder()
                        .topicArn(notificationConfig.getSns().getTopic().getArn())
                        .subject(subject)
                        .message(messageBody)
                        .build();

                PublishResponse response = snsClient.publish(request);

                log.info("SNS notification sent successfully. MessageId: {} for violation: {}",
                        response.messageId(), violation.getRuleId());
                return true;

            } catch (SnsException e) {
                log.error("Failed to send SNS notification for violation {}: {}",
                        violation.getRuleId(), e.awsErrorDetails().errorMessage(), e);
                return false;
            } catch (Exception e) {
                log.error("Unexpected error sending SNS notification for violation {}: {}",
                        violation.getRuleId(), e.getMessage(), e);
                return false;
            }
        });
    }

    /**
     * Send bulk notification for multiple violations
     */
    public CompletableFuture<Boolean> sendBulkViolationNotification(
            CanonicalMessage message,
            java.util.List<Violation> violations) {

        return CompletableFuture.supplyAsync(() -> {
            if (!notificationConfig.isEnabled() || violations.isEmpty()) {
                return false;
            }
            SnsClient snsClient = snsClientProvider.getIfAvailable();
            if (snsClient == null) {
                log.warn("SNS client not available; skipping bulk notification. Check AWS config or set notification.enabled=false for local runs.");
                return false;
            }

            try {
                String subject = String.format("COMPLIANCE ALERT: %d Policy Violations Detected", violations.size());
                String messageBody = buildBulkNotificationMessage(message, violations);

                PublishRequest request = PublishRequest.builder()
                        .topicArn(notificationConfig.getSns().getTopic().getArn())
                        .subject(subject)
                        .message(messageBody)
                        .build();

                PublishResponse response = snsClient.publish(request);

                log.info("Bulk SNS notification sent successfully. MessageId: {} for {} violations",
                        response.messageId(), violations.size());
                return true;

            } catch (Exception e) {
                log.error("Failed to send bulk SNS notification: {}", e.getMessage(), e);
                return false;
            }
        });
    }

    private String buildNotificationSubject(Violation violation) {
        return String.format("COMPLIANCE ALERT: Policy %s Violated", violation.getRuleId());
    }

    private String buildNotificationMessage(CanonicalMessage message, Violation violation) {
        StringBuilder sb = new StringBuilder();

        sb.append("COMPLIANCE POLICY VIOLATION DETECTED\n");
        sb.append("=====================================\n\n");

        sb.append("VIOLATION DETAILS:\n");
        sb.append("- Rule ID: ").append(violation.getRuleId()).append("\n");
        sb.append("- Description: ").append(violation.getDescription()).append("\n");
        sb.append("- Field: ").append(violation.getField()).append("\n");
        sb.append("- Matched Sample: ").append(violation.getMatchedSample()).append("\n");
        sb.append("- Detection Time: ").append(DateTimeFormatter.ISO_INSTANT.format(violation.getDetectedAt())).append("\n\n");

        sb.append("MESSAGE DETAILS:\n");
        sb.append("- Message ID: ").append(message.getMessageId()).append("\n");
        sb.append("- Tenant ID: ").append(message.getTenantId()).append("\n");
        sb.append("- Network: ").append(message.getNetwork()).append("\n");
        sb.append("- Sender: ").append(message.getSender()).append("\n");
        sb.append("- Subject: ").append(truncate(message.getSubject(), 100)).append("\n");
        sb.append("- Recipients: ").append(message.getRecipients()).append("\n\n");

        sb.append("ACTION REQUIRED:\n");
        sb.append("Please review this violation in the compliance dashboard and take appropriate action.\n\n");

        sb.append("This is an automated alert from the Policy Engine Service.\n");

        return sb.toString();
    }

    private String buildBulkNotificationMessage(CanonicalMessage message, java.util.List<Violation> violations) {
        StringBuilder sb = new StringBuilder();

        sb.append("MULTIPLE COMPLIANCE POLICY VIOLATIONS DETECTED\n");
        sb.append("=============================================\n\n");

        sb.append("MESSAGE DETAILS:\n");
        sb.append("- Message ID: ").append(message.getMessageId()).append("\n");
        sb.append("- Tenant ID: ").append(message.getTenantId()).append("\n");
        sb.append("- Network: ").append(message.getNetwork()).append("\n");
        sb.append("- Sender: ").append(message.getSender()).append("\n");
        sb.append("- Subject: ").append(truncate(message.getSubject(), 100)).append("\n\n");

        sb.append("VIOLATIONS (").append(violations.size()).append(" total):\n");
        for (int i = 0; i < violations.size(); i++) {
            Violation v = violations.get(i);
            sb.append(String.format("%d. Rule: %s | Field: %s | Sample: %s\n",
                    i + 1, v.getRuleId(), v.getField(), truncate(v.getMatchedSample(), 50)));
        }

        sb.append("\nACTION REQUIRED:\n");
        sb.append("Multiple policy violations detected for this message. ");
        sb.append("Please review all violations in the compliance dashboard immediately.\n\n");

        sb.append("This is an automated alert from the Policy Engine Service.\n");

        return sb.toString();
    }

    private String truncate(String text, int maxLength) {
        if (text == null) return "N/A";
        return text.length() <= maxLength ? text : text.substring(0, maxLength - 3) + "...";
    }
}