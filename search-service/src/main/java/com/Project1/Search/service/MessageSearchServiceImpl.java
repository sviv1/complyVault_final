package com.Project1.Search.service;

import com.Project1.Search.dto.SearchRequest;
import com.Project1.Search.exception.InvalidSearchRequestException;
import com.Project1.Search.exception.SearchExecutionException;
import com.Project1.Search.model.Message;
import com.Project1.Search.repository.MessageCustomRepository;
import com.Project1.Search.repository.MessageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class MessageSearchServiceImpl implements MessageSearchService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final String DEFAULT_SORT_FIELD = "timestamp";
    
    private final MessageRepository messageRepository;
    private final MessageCustomRepository messageCustomRepository;

    @Override
    public Page<Message> searchMessages(SearchRequest request) {
        validateSearchRequest(request);
        Pageable pageable = createPageable(request);
        return messageCustomRepository.advancedSearch(request, pageable);
    }

    @Override
    public Page<Message> fullTextSearch(String keyword, String tenantId, int page, int size) {
        if (StringUtils.isEmpty(keyword)) {
            throw new InvalidSearchRequestException("Search keyword cannot be empty");
        }
        
        if (StringUtils.isEmpty(tenantId)) {
            throw new InvalidSearchRequestException("Tenant ID is required");
        }
        
        try {
            Pageable pageable = PageRequest.of(
                Math.max(0, page), 
                Math.min(size, MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, DEFAULT_SORT_FIELD)
            );
            
            SearchRequest searchRequest = new SearchRequest();
            searchRequest.setKeyword(keyword);
            searchRequest.setTenantId(tenantId);
            
            return messageCustomRepository.advancedSearch(searchRequest, pageable);
            
        } catch (Exception e) {
            log.error("Error in fullTextSearch: {}", e.getMessage(), e);
            throw new SearchExecutionException("Failed to execute full-text search", e);
        }
    }
    
    @Override
    public Page<Message> searchByField(String field, String value, String tenantId, boolean exactMatch, int page, int size) {
        // Use specialized repository method to properly honor exactMatch semantics
        Pageable pageable = PageRequest.of(
            Math.max(0, page),
            Math.min(size, MAX_PAGE_SIZE),
            Sort.by(Sort.Direction.DESC, DEFAULT_SORT_FIELD)
        );
        return messageCustomRepository.searchByField(tenantId, field, value, exactMatch, pageable);
    }

    @Override
    public Page<Message> searchByTimeRange(String tenantId, Instant start, Instant end, int page, int size) {
        SearchRequest request = new SearchRequest();
        request.setTenantId(tenantId);
        request.setStartDate(start);
        request.setEndDate(end);
        request.setPage(page);
        request.setSize(size);
        
        return searchMessages(request);
    }

    @Override
    public Page<Message> findByNetwork(String tenantId, String network, int page, int size) {
        SearchRequest request = new SearchRequest();
        request.setTenantId(tenantId);
        request.setNetwork(network);
        request.setPage(page);
        request.setSize(size);
        
        return searchMessages(request);
    }

    @Override
    public Page<Message> findByTeam(String tenantId, String team, int page, int size) {
        SearchRequest request = new SearchRequest();
        request.setTenantId(tenantId);
        request.setTeam(team);
        request.setPage(page);
        request.setSize(size);
        
        return searchMessages(request);
    }

    @Override
    public Page<Message> findByParticipantId(String tenantId, String participantId, int page, int size) {
        // In the new schema, we'll search in the recipients list indirectly via keyword
        SearchRequest request = new SearchRequest();
        request.setTenantId(tenantId);
        request.setKeyword(participantId);
        request.setPage(page);
        request.setSize(size);
        
        return searchMessages(request);
    }

    private void validateSearchRequest(SearchRequest request) {
        if (request == null) {
            throw new InvalidSearchRequestException("Search request cannot be null");
        }
        
        if (!StringUtils.hasText(request.getTenantId())) {
            throw new InvalidSearchRequestException("Tenant ID is required");
        }
        
        if (request.getPage() < 0) {
            throw new InvalidSearchRequestException("Page number must be 0 or greater");
        }
        
        if (request.getSize() <= 0 || request.getSize() > MAX_PAGE_SIZE) {
            throw new InvalidSearchRequestException("Page size must be between 1 and " + MAX_PAGE_SIZE);
        }
    }

    private Pageable createPageable(SearchRequest request) {
        Sort.Direction direction = request.isSortAsc() ? Sort.Direction.ASC : Sort.Direction.DESC;
        String sortField = StringUtils.hasText(request.getSortBy()) ? request.getSortBy() : DEFAULT_SORT_FIELD;
        return PageRequest.of(
            request.getPage(),
            request.getSize(),
            Sort.by(direction, sortField)
        );
    }
}