package com.Project1.Search.repository;

import com.Project1.Search.dto.SearchRequest;
import com.Project1.Search.model.Message;
// Removed unused strategy imports
import co.elastic.clients.elasticsearch._types.FieldValue;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch._types.query_dsl.QueryBuilders;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Repository
@RequiredArgsConstructor
public class MessageCustomRepository {

    private final ElasticsearchOperations elasticsearchOperations;

    public Page<Message> advancedSearch(SearchRequest request, Pageable pageable) {
        try {
            log.info("Starting advanced search with request: {}", request);

            // must: tenantId filter
            List<Query> mustClauses = new ArrayList<>();
            mustClauses.add(QueryBuilders.term(t -> t.field("tenantId").value(request.getTenantId())));

            // optional keyword search across fields
            List<Query> shouldClauses = new ArrayList<>();
            if (StringUtils.hasText(request.getKeyword())) {
                String keyword = request.getKeyword();
                if (request.isExactMatch()) {
                    shouldClauses.add(QueryBuilders.term(t -> t.field("subject.keyword").value(keyword)));
                    shouldClauses.add(QueryBuilders.term(t -> t.field("body.keyword").value(keyword)));
                    shouldClauses.add(QueryBuilders.term(t -> t.field("sender.keyword").value(keyword)));
                    shouldClauses.add(QueryBuilders.term(t -> t.field("network").value(keyword)));
                    shouldClauses.add(QueryBuilders.term(t -> t.field("team").value(keyword)));
                    shouldClauses.add(QueryBuilders.term(t -> t.field("recipients").value(keyword)));
                } else {
                    // Non-exact: broaden matching to include substrings and prefixes
                    // 1) Standard match queries on analyzed text fields (token-based)
                    shouldClauses.add(QueryBuilders.match(m -> m.field("subject").query(keyword)));
                    shouldClauses.add(QueryBuilders.match(m -> m.field("body").query(keyword)));
                    shouldClauses.add(QueryBuilders.match(m -> m.field("sender").query(keyword)));

                    // 2) Wildcard queries on keyword subfields to allow substring matches within the whole field value
                    String wc = "*" + keyword + "*";
                    shouldClauses.add(QueryBuilders.wildcard(w -> w.field("subject.keyword").value(wc)));
                    shouldClauses.add(QueryBuilders.wildcard(w -> w.field("body.keyword").value(wc)));
                    shouldClauses.add(QueryBuilders.wildcard(w -> w.field("sender.keyword").value(wc)));

                    // 3) Exact terms for non-text keyword fields for equality
                    shouldClauses.add(QueryBuilders.term(t -> t.field("network").value(keyword)));
                    shouldClauses.add(QueryBuilders.term(t -> t.field("team").value(keyword)));
                    shouldClauses.add(QueryBuilders.term(t -> t.field("recipients").value(keyword)));
                }
            }

            // Field-specific filters
            if (StringUtils.hasText(request.getMessageId())) {
                mustClauses.add(QueryBuilders.term(t -> t.field("messageId").value(request.getMessageId())));
            }
            if (StringUtils.hasText(request.getSender())) {
                mustClauses.add(QueryBuilders.match(m -> m.field("sender").query(request.getSender())));
            }
            if (StringUtils.hasText(request.getSubject())) {
                mustClauses.add(QueryBuilders.match(m -> m.field("subject").query(request.getSubject())));
            }
            if (StringUtils.hasText(request.getBody())) {
                mustClauses.add(QueryBuilders.match(m -> m.field("body").query(request.getBody())));
            }
            if (StringUtils.hasText(request.getNetwork())) {
                mustClauses.add(QueryBuilders.term(t -> t.field("network").value(request.getNetwork())));
            } else if (request.getNetworks() != null && !request.getNetworks().isEmpty()) {
                List<FieldValue> values = request.getNetworks().stream().map(FieldValue::of).toList();
                mustClauses.add(QueryBuilders.terms(t -> t.field("network").terms(ts -> ts.value(values))));
            }
            if (StringUtils.hasText(request.getTeam())) {
                mustClauses.add(QueryBuilders.term(t -> t.field("team").value(request.getTeam())));
            } else if (request.getTeams() != null && !request.getTeams().isEmpty()) {
                List<FieldValue> values = request.getTeams().stream().map(FieldValue::of).toList();
                mustClauses.add(QueryBuilders.terms(t -> t.field("team").terms(ts -> ts.value(values))));
            }

            // Date range
            Instant start = request.getStartDate();
            Instant end = request.getEndDate();
            if (start != null || end != null) {
                mustClauses.add(QueryBuilders.range(r -> {
                    r.field("timestamp");
                    if (start != null) r.gte(JsonUtil.jsonEpochMillis(start));
                    if (end != null) r.lte(JsonUtil.jsonEpochMillis(end));
                    return r;
                }));
            }

            Query boolQuery = QueryBuilders.bool(b -> {
                b.must(mustClauses);
                if (!shouldClauses.isEmpty()) {
                    b.should(shouldClauses);
                    b.minimumShouldMatch("1");
                }
                return b;
            });

            NativeQuery query = NativeQuery.builder()
                    .withQuery(boolQuery)
                    .withPageable(pageable)
                    .build();

            SearchHits<Message> searchHits = elasticsearchOperations.search(query, Message.class);
            List<Message> messages = searchHits.getSearchHits().stream()
                    .map(SearchHit::getContent)
                    .collect(Collectors.toList());

            log.info("Search completed with {} results", messages.size());
            return new PageImpl<>(messages, pageable, searchHits.getTotalHits());
        } catch (Exception e) {
            log.error("Error in advanced search: {}", e.getMessage(), e);
            throw new RuntimeException("Search failed: " + e.getMessage(), e);
        }
    }

    public Page<Message> searchByField(String tenantId, String field, String value, boolean exactMatch, Pageable pageable) {
        try {
            List<Query> mustClauses = new ArrayList<>();
            mustClauses.add(QueryBuilders.term(t -> t.field("tenantId").value(tenantId)));

            Query fieldQuery;
            if (exactMatch) {
                // Use .keyword for text fields if applicable
                String exactField = switch (field) {
                    case "subject", "sender", "body" -> field + ".keyword";
                    default -> field;
                };
                fieldQuery = QueryBuilders.term(t -> t.field(exactField).value(value));
            } else {
                // Use match for non-exact
                fieldQuery = QueryBuilders.match(m -> m.field(field).query(value));
            }
            mustClauses.add(fieldQuery);

            Query boolQuery = QueryBuilders.bool(b -> b.must(mustClauses));

            NativeQuery query = NativeQuery.builder()
                    .withQuery(boolQuery)
                    .withPageable(pageable)
                    .build();

            SearchHits<Message> searchHits = elasticsearchOperations.search(query, Message.class);
            List<Message> messages = searchHits.getSearchHits().stream()
                    .map(SearchHit::getContent)
                    .collect(Collectors.toList());

            return new PageImpl<>(messages, pageable, searchHits.getTotalHits());

        } catch (Exception e) {
            log.error("Error in searchByField: {}", e.getMessage(), e);
            throw new RuntimeException("Search by field failed: " + e.getMessage(), e);
        }
    }

    // Small util for epoch millis to JSON number without bringing extra libs into templates
    private static class JsonUtil {
        static co.elastic.clients.json.JsonData jsonEpochMillis(Instant instant) {
            return co.elastic.clients.json.JsonData.of(instant.toEpochMilli());
        }
    }
}