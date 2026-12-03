package com.Project1.Search.controller;

import com.Project1.Search.dto.SearchRequest;
import com.Project1.Search.facade.SearchFacade;
import com.Project1.Search.model.Message;
import com.Project1.Search.service.MessageSearchService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(SearchController.class)
class SearchControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MessageSearchService searchService;

    @MockitoBean
    private SearchFacade searchFacade;

    private Page<Message> messagePage;

    @BeforeEach
    void setUp() {
        Message msg = new Message();
        msg.setId("123");
        msg.setTenantId("debs0202");
        msg.setSender("sender@test.com");
        msg.setSubject("Hi this is abc");

        messagePage = new PageImpl<>(List.of(msg), PageRequest.of(0, 20), 1);
    }

    @Test
    void testSearch() throws Exception {
        Mockito.when(searchFacade.search(any(SearchRequest.class))).thenReturn(messagePage);

        mockMvc.perform(post("/api/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "tenantId": "debs0202",
                              "keyword": "abc",
                              "page": 0,
                              "size": 10
                            }
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].tenantId").value("debs0202"))
                .andExpect(jsonPath("$.content[0].subject").value("Hi this is abc"));
    }

    @Test
    void testFullTextSearch() throws Exception {
        Mockito.when(searchService.fullTextSearch(anyString(), anyString(), anyInt(), anyInt()))
                .thenReturn(messagePage);

        mockMvc.perform(get("/api/search/keyword/debs0202")
                        .param("keyword", "abc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].tenantId").value("debs0202"));
    }

    @Test
    void testSearchByField() throws Exception {
        Mockito.when(searchService.searchByField(anyString(), anyString(), anyString(), anyBoolean(), anyInt(), anyInt()))
                .thenReturn(messagePage);

        mockMvc.perform(get("/api/search/field/debs0202/subject")
                        .param("value", "Hi")
                        .param("exactMatch", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].subject").value("Hi this is abc"));
    }

    @Test
    void testSearchByTimeRange() throws Exception {
        Mockito.when(searchService.searchByTimeRange(anyString(), any(), any(), anyInt(), anyInt()))
                .thenReturn(messagePage);

        mockMvc.perform(get("/api/search/timerange/debs0202")
                        .param("start", Instant.now().minusSeconds(3600).toString())
                        .param("end", Instant.now().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].tenantId").value("debs0202"));
    }

    @Test
    void testFindByNetwork() throws Exception {
        Mockito.when(searchService.findByNetwork(anyString(), anyString(), anyInt(), anyInt()))
                .thenReturn(messagePage);

        mockMvc.perform(get("/api/search/network/debs0202/email"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].tenantId").value("debs0202"));
    }

    @Test
    void testFindByTeam() throws Exception {
        Mockito.when(searchService.findByTeam(anyString(), anyString(), anyInt(), anyInt()))
                .thenReturn(messagePage);

        mockMvc.perform(get("/api/search/team/debs0202/team1"))
                .andExpect(status().isOk());
    }

    @Test
    void testFindByParticipant() throws Exception {
        Mockito.when(searchService.findByParticipantId(anyString(), anyString(), anyInt(), anyInt()))
                .thenReturn(messagePage);

        mockMvc.perform(get("/api/search/participant/debs0202/user1"))
                .andExpect(status().isOk());
    }
}
