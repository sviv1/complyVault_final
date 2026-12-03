package com.Project1.Search.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.IndexOperations;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

import com.Project1.Search.model.Message;

@RestController
@RequestMapping("/api/health")
@RequiredArgsConstructor
public class HealthController {

    private final ElasticsearchOperations elasticsearchOperations;

    @GetMapping("/elasticsearch")
    public ResponseEntity<Map<String, Object>> elasticsearchHealth() {
        IndexOperations idx = elasticsearchOperations.indexOps(Message.class);
        boolean exists = false;
        try {
            exists = idx.exists();
        } catch (Exception ignored) {
        }
        Map<String, Object> body = new HashMap<>();
        body.put("index", idx.getIndexCoordinates().getIndexName());
        body.put("exists", exists);
        return ResponseEntity.ok(body);
    }
}
