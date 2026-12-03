package com.Project1.Search.facade;

import com.Project1.Search.dto.SearchRequest;
import com.Project1.Search.model.Message;
import com.Project1.Search.service.MessageSearchService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.data.domain.Page;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class SearchFacadeTest {

    @Mock
    private MessageSearchService searchService;

    @InjectMocks
    private SearchFacade facade;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void search_whenKeywordPresent_delegatesToSearchMessages_withSameRequest() {
        // given
        SearchRequest request = new SearchRequest();
        request.setTenantId("t1");
        request.setKeyword("hello");
        request.setExactMatch(true);
        Page<Message> expected = Page.empty();
        when(searchService.searchMessages(any(SearchRequest.class))).thenReturn(expected);

        // when
        Page<Message> result = facade.search(request);

        // then
        assertThat(result).isSameAs(expected);
        ArgumentCaptor<SearchRequest> captor = ArgumentCaptor.forClass(SearchRequest.class);
        verify(searchService).searchMessages(captor.capture());
        assertThat(captor.getValue()).isSameAs(request);
        // ensure we did not call time range variant
        verify(searchService, never()).searchByTimeRange(anyString(), any(), any(), anyInt(), anyInt());
    }

    @Test
    void search_whenNoKeywordButTimeRangeProvided_delegatesToSearchByTimeRange() {
        // given
        SearchRequest request = new SearchRequest();
        request.setTenantId("tenant-1");
        request.setStartDate(Instant.parse("2024-01-01T00:00:00Z"));
        request.setEndDate(Instant.parse("2024-02-01T00:00:00Z"));
        request.setPage(2);
        request.setSize(10);
        Page<Message> expected = Page.empty();
        when(searchService.searchByTimeRange(anyString(), any(), any(), anyInt(), anyInt())).thenReturn(expected);

        // when
        Page<Message> result = facade.search(request);

        // then
        assertThat(result).isSameAs(expected);
        verify(searchService).searchByTimeRange("tenant-1", request.getStartDate(), request.getEndDate(), 2, 10);
        verify(searchService, never()).searchMessages(any());
    }

    @Test
    void search_whenNoKeywordAndNoDates_fallsBackToSearchMessages() {
        // given
        SearchRequest request = new SearchRequest();
        request.setTenantId("tenant-2");
        Page<Message> expected = Page.empty();
        when(searchService.searchMessages(any(SearchRequest.class))).thenReturn(expected);

        // when
        Page<Message> result = facade.search(request);

        // then
        assertThat(result).isSameAs(expected);
        verify(searchService).searchMessages(request);
    }
}
