package com.complyvault.policy_engine.api;

import com.complyvault.policy_engine.model.CanonicalMessage;
import com.complyvault.policy_engine.model.Violation;
import com.complyvault.policy_engine.service.PolicyEvaluator;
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

import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EvaluatorController.class)
@AutoConfigureMockMvc(addFilters = false)
class EvaluatorControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private PolicyEvaluator policyEvaluator;

    @Test
    void evaluateMessage_returns200() throws Exception {
        Mockito.when(policyEvaluator.evaluate(any(CanonicalMessage.class)))
                .thenReturn(List.of());

        CanonicalMessage msg = CanonicalMessage.builder()
                .messageId("m-1")
                .tenantId("t-1")
                .network("email")
                .subject("hello")
                .build();

        mockMvc.perform(post("/api/evaluator/test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(msg)))
                .andExpect(status().isOk());
    }
}
