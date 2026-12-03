package com.Project1.IngestionAndValidation.services;

import com.Project1.IngestionAndValidation.kafka.MessageProducer;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Service;

@Service
public class MessageProducerService {

    private final MessageProducer messageProducer;  // ✅ Make it final

    // ✅ Constructor injection – no @Autowired needed
    public MessageProducerService(MessageProducer messageProducer) {
        this.messageProducer = messageProducer;
    }

    public void produceMessage(ObjectNode message) {
        messageProducer.sendMessage(message);
    }
}
