package com.complyvault.policy_engine.service.validation;

import com.complyvault.policy_engine.model.CanonicalMessage;
import com.complyvault.policy_engine.model.Violation;
import com.complyvault.policy_engine.model.policy.Policy;
import com.complyvault.policy_engine.service.PolicyLoader;
import com.complyvault.policy_engine.service.ValidationStrategy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class RegexValidationStrategy implements ValidationStrategy {

    private final PolicyLoader policyLoader;

    @Override
    public List<Violation> validate(CanonicalMessage message) {
        List<Violation> violations = new ArrayList<>();
        System.out.println("3 - Reached the part till here");
        try{

        for (Policy policy : policyLoader.getPolicies()) {
            System.out.println("Policy: " + policy);
            // 1. Check "when" condition (network)
            if (policy.getWhen() != null &&
                    policy.getWhen().getNetworkEquals() != null &&
                    !policy.getWhen().getNetworkEquals().equalsIgnoreCase(message.getNetwork())) {
                System.out.println("1-entered into if, so skipping this policy");
                continue; // skip this policy
            }

            // 2. Extract the field value from message
            String fieldValue = extractField(message, policy.getField());
            if (fieldValue == null){
                System.out.println("2-entered into if, so skipping this policy");
                continue;
            }

            // 3. Apply regex
            Pattern regex = Pattern.compile(policy.getPattern());
            Matcher matcher = regex.matcher(fieldValue);

            if (matcher.find()) {
                System.out.println("3-entered into if, so skipping this policy");
                violations.add(Violation.builder()
                        .messageId(message.getMessageId())
                        .tenantId(message.getTenantId())
                        .ruleId(policy.getRuleId())
                        .field(policy.getField())
                        .matchedSample(matcher.group())
                        .description(policy.getDescription())
                        .detectedAt(Instant.now())
                        .build());
            }
        }
        }catch(Exception e){
            System.out.println("Exception in validate method: " + e.getMessage());
        }

        return violations;
    }

    private String extractField(CanonicalMessage msg, String fieldName) {
        String f = fieldName == null ? "" : fieldName.toLowerCase();

        return switch (f) {
            case "subject" -> msg.getSubject();
            case "body", "text" -> msg.getBody();
            case "from", "sender" -> msg.getSender();
            case "recipients" -> msg.getRecipients() != null ? String.join(",", msg.getRecipients()) : null;
            default -> null;
        };
    }
}