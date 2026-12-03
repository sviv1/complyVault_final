package com.Project1.Search.facade;

import com.Project1.Search.dto.SearchRequest;
import com.Project1.Search.model.Message;
import com.Project1.Search.service.MessageSearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
public class SearchFacade {
    private final MessageSearchService searchService;

    public Page<Message> search(SearchRequest request) {
        // Preserve all request flags (like exactMatch) by delegating to searchMessages for keyword searches too
        if (StringUtils.hasText(request.getKeyword())) {
            return searchService.searchMessages(request);
        }
        if (request.getStartDate() != null || request.getEndDate() != null) {
            return searchService.searchByTimeRange(
                request.getTenantId(),
                request.getStartDate(),
                request.getEndDate(),
                request.getPage(),
                request.getSize()
            );
        }
        // Fallback to advanced search which supports field filters
        return searchService.searchMessages(request);
    }
}
