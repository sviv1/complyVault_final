package com.Project1.Search.config;

import com.Project1.Search.model.Message;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.IndexOperations;
import org.springframework.data.elasticsearch.core.document.Document;

import jakarta.annotation.PostConstruct;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class ElasticsearchIndexInitializer {

    private final ElasticsearchOperations elasticsearchOperations;

    @PostConstruct
    public void init() {
        try {
            IndexOperations indexOps = elasticsearchOperations.indexOps(Message.class);
            String indexName = indexOps.getIndexCoordinates().getIndexName();

            if (!indexOps.exists()) {
                log.info("Creating index: {}", indexName);
                boolean created = indexOps.create();
                log.info("Index {} created: {}", indexName, created);
            }

            // Always update mapping in case it changed
            Document mapping = indexOps.createMapping(Message.class);
            boolean mappingUpdated = indexOps.putMapping(mapping);
            log.info("Index {} mapping updated: {}", indexName, mappingUpdated);

            // Verify the index is actually there
            if (!indexOps.exists()) {
                throw new IllegalStateException("Failed to verify index creation for " + indexName);
            }

        } catch (Exception e) {
            log.error("Failed to initialize Elasticsearch index: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to initialize Elasticsearch index", e);
        }
    }
}
