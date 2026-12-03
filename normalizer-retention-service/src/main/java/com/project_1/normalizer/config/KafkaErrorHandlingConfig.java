package com.project_1.normalizer.config;

import com.project_1.normalizer.normaliser_exceptions.JsonParseException;
import com.project_1.normalizer.normaliser_exceptions.ValidationException;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.util.backoff.FixedBackOff;

import java.util.function.BiFunction;

@Configuration
public class KafkaErrorHandlingConfig {

    @Bean
    public DeadLetterPublishingRecoverer deadLetterPublishingRecoverer(KafkaTemplate<String, String> kafkaTemplate) {
        // Route failures to <topic>.DLT, same partition as original
        BiFunction<org.apache.kafka.clients.consumer.ConsumerRecord<?, ?>, Exception, TopicPartition> resolver = (record, ex) ->
                new TopicPartition(record.topic() + ".DLT", record.partition());
        return new DeadLetterPublishingRecoverer(kafkaTemplate, resolver);
    }

    @Bean
    public DefaultErrorHandler defaultErrorHandler(DeadLetterPublishingRecoverer dltRecoverer) {
        // No retries; immediately route to DLT for configured exceptions
        DefaultErrorHandler errorHandler = new DefaultErrorHandler(dltRecoverer, new FixedBackOff(0L, 0L));
        // Mark common data issues as non-retryable
        errorHandler.addNotRetryableExceptions(ValidationException.class, JsonParseException.class);
        return errorHandler;
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, String> kafkaListenerContainerFactory(
            ConsumerFactory<String, String> consumerFactory,
            DefaultErrorHandler defaultErrorHandler) {
        ConcurrentKafkaListenerContainerFactory<String, String> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);
        factory.setCommonErrorHandler(defaultErrorHandler);
        return factory;
    }
}
