package com.complyvault.policy_engine.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "notification")
public class NotificationConfigProperties {

    private boolean enabled = true;
    private Sns sns = new Sns();

    @Data
    public static class Sns {
        private Topic topic = new Topic();

        @Data
        public static class Topic {
            private String arn;
        }
    }
}