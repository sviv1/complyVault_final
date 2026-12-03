package com.Project1.Search.config;

import org.springframework.kafka.core.ConsumerFactory;

public interface ConsumerFactoryCreator {
    ConsumerFactory<String, String> createConsumerFactory();
}
