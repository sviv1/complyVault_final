package com.complyvault.policy_engine.api;

import com.complyvault.policy_engine.model.Violation;
import com.complyvault.policy_engine.service.ViolationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ViolationController.class)
@AutoConfigureMockMvc(addFilters = false)
class ViolationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ViolationService violationService;

    @Test
    void listForTenant_ok() throws Exception {
        Mockito.when(violationService.list(eq("tenant-1"), eq(null)))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/violations/tenant/{tenantId}", "tenant-1"))
                .andExpect(status().isOk());
    }

    @Test
    void review_ok() throws Exception {
        Mockito.when(violationService.markAsReviewed(eq("tenant-1"), any(UUID.class)))
                .thenReturn(Violation.builder().id(UUID.randomUUID()).build());

        mockMvc.perform(post("/api/violations/tenant/{tenantId}/{id}/review", "tenant-1", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }
}
