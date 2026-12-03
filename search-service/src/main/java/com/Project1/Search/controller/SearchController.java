package com.Project1.Search.controller;

import com.Project1.Search.dto.SearchRequest;
import com.Project1.Search.model.Message;
import com.Project1.Search.service.MessageSearchService;
import com.Project1.Search.facade.SearchFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
public class SearchController {

    private final MessageSearchService searchService;
    private final SearchFacade searchFacade;

    @PostMapping
    public ResponseEntity<Page<Message>> search(@RequestBody @jakarta.validation.Valid SearchRequest request) {
        return ResponseEntity.ok(searchFacade.search(request));
    }

    // Keyword search
    @GetMapping("/keyword/{tenantId}")
    public ResponseEntity<Page<Message>> fullTextSearch(
            @PathVariable String tenantId,
            @RequestParam String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(searchService.fullTextSearch(keyword, tenantId, page, size));
    }

    // Generic field search
    @GetMapping("/field/{tenantId}/{field}")
    public ResponseEntity<Page<Message>> searchByField(
            @PathVariable String tenantId,
            @PathVariable String field,
            @RequestParam String value,
            @RequestParam(defaultValue = "false") boolean exactMatch,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(searchService.searchByField(field, value, tenantId, exactMatch, page, size));
    }

    // Time range search
    //working
    @GetMapping("/timerange/{tenantId}")
    public ResponseEntity<Page<Message>> searchByTimeRange(
            @PathVariable String tenantId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant end,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(searchService.searchByTimeRange(tenantId, start, end, page, size));
    }

    // Network filter
    //working
    @GetMapping("/network/{tenantId}/{network}")
    public ResponseEntity<Page<Message>> findByNetwork(
            @PathVariable String tenantId,
            @PathVariable String network,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(searchService.findByNetwork(tenantId, network, page, size));
    }

    // Team filter
    @GetMapping("/team/{tenantId}/{team}")
    public ResponseEntity<Page<Message>> findByTeam(
            @PathVariable String tenantId,
            @PathVariable String team,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(searchService.findByTeam(tenantId, team, page, size));
    }

    // Participant (recipient) search
    @GetMapping("/participant/{tenantId}/{participantId}")
    public ResponseEntity<Page<Message>> findByParticipantId(
            @PathVariable String tenantId,
            @PathVariable String participantId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(searchService.findByParticipantId(tenantId, participantId, page, size));
    }
}