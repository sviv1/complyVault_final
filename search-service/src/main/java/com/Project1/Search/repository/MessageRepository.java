package com.Project1.Search.repository;

import com.Project1.Search.model.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface MessageRepository extends ElasticsearchRepository<Message, String> {

    Page<Message> findByTenantId(String tenantId, Pageable pageable);
    Page<Message> findByTenantIdAndNetwork(String tenantId, String network, Pageable pageable);
    Page<Message> findByTenantIdAndTimestampBetween(String tenantId, Instant start, Instant end, Pageable pageable);

    Optional<Message> findByMessageId(String messageId);
}