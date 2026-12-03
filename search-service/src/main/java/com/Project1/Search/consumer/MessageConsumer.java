package com.Project1.Search.consumer;

import com.Project1.Search.mapper.MessageMapper;
import com.Project1.Search.model.Message;
import com.Project1.Search.service.MessagePersistenceService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class MessageConsumer extends MessageConsumerTemplate {

    private final MessageMapper messageMapper;

    public MessageConsumer(MessagePersistenceService messagePersistenceService,
                           com.Project1.Search.service.DeadLetterProducer deadLetterProducer,
                           MessageMapper messageMapper) {
        super(messagePersistenceService, deadLetterProducer);
        this.messageMapper = messageMapper;
    }

    @Override
    protected Message deserialize(String messageJson) throws Exception {
        return messageMapper.mapToMessage(messageJson);
    }

    // Listen to the canonical messages produced by the normalizer (topic configurable)
    @KafkaListener(topics = "${search.kafka.consumer.topic:elasticsearch-topic}", groupId = "${spring.kafka.consumer.group-id:search-service}")
    public void consume(String messageJson) {
        consumeTemplate(messageJson);
    }
}
