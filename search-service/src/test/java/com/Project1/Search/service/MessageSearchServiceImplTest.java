package com.Project1.Search.service;

import com.Project1.Search.dto.SearchRequest;
import com.Project1.Search.exception.InvalidSearchRequestException;
import com.Project1.Search.exception.SearchExecutionException;
import com.Project1.Search.model.Message;
import com.Project1.Search.repository.MessageCustomRepository;
import com.Project1.Search.repository.MessageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.data.domain.*;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MessageSearchServiceImplTest {

    @Mock
    private MessageRepository messageRepository;

    @Mock
    private MessageCustomRepository messageCustomRepository;

    @InjectMocks
    private MessageSearchServiceImpl service;

    @BeforeEach
    void init() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void searchMessages_validRequest_passesPageableAndDelegates() {
        // arrange
        final SearchRequest req = baseRequest();
        req.setSortAsc(true);
        req.setSortBy("sender");

        Page<Message> page = new PageImpl<>(List.of(),
                PageRequest.of(1, 20, Sort.by(Sort.Direction.ASC, "sender")),
                0);

        when(messageCustomRepository.advancedSearch(any(SearchRequest.class), any(Pageable.class)))
                .thenReturn(page);

        // act
        Page<Message> result = service.searchMessages(req);

        // assert
        assertThat(result).isSameAs(page);

        ArgumentCaptor<SearchRequest> reqCaptor = ArgumentCaptor.forClass(SearchRequest.class);
        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);

        verify(messageCustomRepository).advancedSearch(reqCaptor.capture(), pageableCaptor.capture());

        SearchRequest capturedReq = reqCaptor.getValue();
        Pageable p = pageableCaptor.getValue();

        // Compare request objects field by field
        assertThat(capturedReq).usingRecursiveComparison().isEqualTo(req);

        assertThat(p.getPageNumber()).isEqualTo(1);
        assertThat(p.getPageSize()).isEqualTo(20);
        assertThat(p.getSort().getOrderFor("sender").getDirection()).isEqualTo(Sort.Direction.ASC);
    }

    @Test
    void searchMessages_nullRequest_throws() {
        assertThatThrownBy(() -> service.searchMessages(null))
                .isInstanceOf(InvalidSearchRequestException.class)
                .hasMessageContaining("cannot be null");
    }

    @Test
    void searchMessages_missingTenant_throws() {
        final SearchRequest req = baseRequest();
        req.setTenantId(null);
        assertThatThrownBy(() -> service.searchMessages(req))
                .isInstanceOf(InvalidSearchRequestException.class)
                .hasMessageContaining("Tenant ID is required");
    }

    @Test
    void searchMessages_invalidPageOrSize_throws() {
        // Case 1: negative page
        SearchRequest req1 = baseRequest();
        req1.setPage(-1);
        assertThatThrownBy(() -> service.searchMessages(req1))
                .isInstanceOf(InvalidSearchRequestException.class);

        // Case 2: size = 0
        SearchRequest req2 = baseRequest();
        req2.setSize(0);
        assertThatThrownBy(() -> service.searchMessages(req2))
                .isInstanceOf(InvalidSearchRequestException.class);

        // Case 3: size > 100
        SearchRequest req3 = baseRequest();
        req3.setSize(101);
        assertThatThrownBy(() -> service.searchMessages(req3))
                .isInstanceOf(InvalidSearchRequestException.class);
    }

    @Test
    void fullTextSearch_happyPath_clampsPaging_andDelegates() {
        when(messageCustomRepository.advancedSearch(any(SearchRequest.class), any(Pageable.class)))
                .thenReturn(Page.empty());

        Page<Message> result = service.fullTextSearch("kw", "tenant", -5, 500);

        assertThat(result).isNotNull();

        ArgumentCaptor<SearchRequest> reqCap = ArgumentCaptor.forClass(SearchRequest.class);
        ArgumentCaptor<Pageable> pageCap = ArgumentCaptor.forClass(Pageable.class);
        verify(messageCustomRepository).advancedSearch(reqCap.capture(), pageCap.capture());

        SearchRequest passedReq = reqCap.getValue();
        assertThat(passedReq.getKeyword()).isEqualTo("kw");
        assertThat(passedReq.getTenantId()).isEqualTo("tenant");

        Pageable pageable = pageCap.getValue();
        assertThat(pageable.getPageNumber()).isEqualTo(0);   // clamped from -5
        assertThat(pageable.getPageSize()).isEqualTo(100);  // clamped from 500 to MAX

        Sort.Order order = pageable.getSort().getOrderFor("timestamp");
        assertThat(order).isNotNull();
        assertThat(order.getDirection()).isEqualTo(Sort.Direction.DESC);
    }

    @Test
    void fullTextSearch_emptyKeyword_throwsInvalid() {
        assertThatThrownBy(() -> service.fullTextSearch(" ", "tenant", 0, 10))
                .isInstanceOf(InvalidSearchRequestException.class)
                .hasMessageContaining("keyword");
    }

    @Test
    void fullTextSearch_emptyTenant_throwsInvalid() {
        assertThatThrownBy(() -> service.fullTextSearch("kw", "", 0, 10))
                .isInstanceOf(InvalidSearchRequestException.class)
                .hasMessageContaining("Tenant ID");
    }

    @Test
    void fullTextSearch_repositoryThrows_wrapsInSearchExecutionException() {
        when(messageCustomRepository.advancedSearch(any(), any()))
                .thenThrow(new RuntimeException("boom"));
        assertThatThrownBy(() -> service.fullTextSearch("kw", "tenant", 0, 10))
                .isInstanceOf(SearchExecutionException.class)
                .hasMessageContaining("full-text search");
    }

    @Test
    void searchByField_delegatesToCustomRepositoryWithExactMatch() {
        when(messageCustomRepository.searchByField(anyString(), anyString(), anyString(), anyBoolean(), any(Pageable.class)))
                .thenReturn(Page.empty());

        Page<Message> res = service.searchByField("sender", "alice", "t1", true, 3, 7);

        assertThat(res).isNotNull();
        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(messageCustomRepository).searchByField(eq("t1"), eq("sender"), eq("alice"), eq(true), pageableCaptor.capture());

        Pageable p = pageableCaptor.getValue();
        assertThat(p.getPageNumber()).isEqualTo(3);
        assertThat(p.getPageSize()).isEqualTo(7);
        assertThat(p.getSort().getOrderFor("timestamp").getDirection()).isEqualTo(Sort.Direction.DESC);
    }

    @Test
    void searchByTimeRange_buildsRequestAndDelegates() {
        when(messageCustomRepository.advancedSearch(any(SearchRequest.class), any(Pageable.class)))
                .thenReturn(Page.empty());

        Instant s = Instant.parse("2023-01-01T00:00:00Z");
        Instant e = Instant.parse("2023-12-31T23:59:59Z");
        Page<Message> res = service.searchByTimeRange("tenant-9", s, e, 4, 15);

        assertThat(res).isNotNull();
        ArgumentCaptor<SearchRequest> reqCap = ArgumentCaptor.forClass(SearchRequest.class);
        verify(messageCustomRepository).advancedSearch(reqCap.capture(), any(Pageable.class));

        SearchRequest passed = reqCap.getValue();
        assertThat(passed.getTenantId()).isEqualTo("tenant-9");
        assertThat(passed.getStartDate()).isEqualTo(s);
        assertThat(passed.getEndDate()).isEqualTo(e);
        assertThat(passed.getPage()).isEqualTo(4);
        assertThat(passed.getSize()).isEqualTo(15);
    }

    @Test
    void findByNetwork_buildsRequestAndDelegates() {
        when(messageCustomRepository.advancedSearch(any(SearchRequest.class), any(Pageable.class)))
                .thenReturn(Page.empty());

        service.findByNetwork("tenant", "slack", 1, 5);

        ArgumentCaptor<SearchRequest> reqCap = ArgumentCaptor.forClass(SearchRequest.class);
        verify(messageCustomRepository).advancedSearch(reqCap.capture(), any(Pageable.class));
        assertThat(reqCap.getValue().getNetwork()).isEqualTo("slack");
    }

    @Test
    void findByTeam_buildsRequestAndDelegates() {
        when(messageCustomRepository.advancedSearch(any(SearchRequest.class), any(Pageable.class)))
                .thenReturn(Page.empty());

        service.findByTeam("tenant", "team-blue", 0, 20);

        ArgumentCaptor<SearchRequest> reqCap = ArgumentCaptor.forClass(SearchRequest.class);
        verify(messageCustomRepository).advancedSearch(reqCap.capture(), any(Pageable.class));
        assertThat(reqCap.getValue().getTeam()).isEqualTo("team-blue");
    }

    @Test
    void findByParticipantId_setsKeyword_andDelegates() {
        when(messageCustomRepository.advancedSearch(any(SearchRequest.class), any(Pageable.class)))
                .thenReturn(Page.empty());

        service.findByParticipantId("tenant", "user-123", 2, 30);

        ArgumentCaptor<SearchRequest> reqCap = ArgumentCaptor.forClass(SearchRequest.class);
        verify(messageCustomRepository).advancedSearch(reqCap.capture(), any(Pageable.class));
        assertThat(reqCap.getValue().getKeyword()).isEqualTo("user-123");
    }

    private SearchRequest baseRequest() {
        SearchRequest r = new SearchRequest();
        r.setTenantId("tenant");
        r.setPage(1);
        r.setSize(20);
        return r;
    }
}
