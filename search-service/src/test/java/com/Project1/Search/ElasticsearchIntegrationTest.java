package com.Project1.Search;

import com.Project1.Search.model.Message;
import com.Project1.Search.repository.MessageRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@org.junit.jupiter.api.Disabled("Requires a running Elasticsearch instance or Testcontainers; disable in unit test suite")
public class ElasticsearchIntegrationTest {

    @Autowired
    private MessageRepository messageRepository;

    @Autowired
    private ElasticsearchOperations elasticsearchOperations;

    private final String testMessageId = UUID.randomUUID().toString();
    private final String testTenantId = "test-tenant-1";

    @BeforeEach
    void setUp() {
        // Ensure the index exists before each test
        elasticsearchOperations.indexOps(Message.class).create();
        elasticsearchOperations.indexOps(Message.class).putMapping();
    }

    @AfterEach
    void tearDown() {
        // Clean up after each test
        messageRepository.deleteAll();
    }

    @Test
    void shouldSaveAndRetrieveMessage() {
        // Given
        Message message = createTestMessage();

        // When
        Message savedMessage = messageRepository.save(message);

        // Then
        assertThat(savedMessage).isNotNull();
        assertThat(savedMessage.getId()).isNotBlank();

        // When
        var found = messageRepository.findById(savedMessage.getId());

        // Then
        assertThat(found).isPresent();
        assertThat(found.get().getMessageId()).isEqualTo(testMessageId);
        assertThat(found.get().getTenantId()).isEqualTo(testTenantId);
    }

    @Test
    void shouldFindByTenantId() {
        // Given
        Message message1 = createTestMessage();
        Message message2 = createTestMessage();
        message2.setTenantId("another-tenant");

        messageRepository.saveAll(List.of(message1, message2));

        // When
        var results = messageRepository.findByTenantId(testTenantId, null);

        // Then
        assertThat(results).hasSize(1);
        assertThat(results.getContent().get(0).getTenantId()).isEqualTo(testTenantId);
    }

    @Test
    void shouldFindByMessageId() {
        // Given
        Message message = createTestMessage();
        messageRepository.save(message);

        // When
        var found = messageRepository.findByMessageId(testMessageId);

        // Then
        assertThat(found).isPresent();
        assertThat(found.get().getMessageId()).isEqualTo(testMessageId);
    }

    private Message createTestMessage() {
        return Message.builder()
                .messageId(testMessageId)
                .tenantId(testTenantId)
                .network("test-network")
                .sender("test-sender@example.com")
                .timestamp(Instant.now())
                .subject("Test Subject")
                .body("This is a test message body")
                .recipients(List.of("recipient1@example.com", "recipient2@example.com"))
                .team("test-team")
                .rawFileRef("test-file-ref")
                .build();
    }
}
