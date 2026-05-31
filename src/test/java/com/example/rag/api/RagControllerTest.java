package com.example.rag.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.rag.model.HealthResponse;
import com.example.rag.service.DocumentIngestionService;
import com.example.rag.service.HealthService;
import com.example.rag.service.RagQueryService;
import com.example.rag.service.RagServiceUnavailableException;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(RagController.class)
class RagControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DocumentIngestionService documentIngestionService;

    @MockitoBean
    private RagQueryService ragQueryService;

    @MockitoBean
    private HealthService healthService;

    @Test
    void returnsServiceUnavailableForQueryDependencyFailures() throws Exception {
        when(ragQueryService.query(any())).thenThrow(new RagServiceUnavailableException(
                "Unable to generate an answer with Ollama.", new RuntimeException("down")));

        mockMvc.perform(post("/api/rag/query")
                        .contentType("application/json")
                        .content("{\"question\":\"hello\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value("Unable to generate an answer with Ollama."));
    }

    @Test
    void returnsServiceUnavailableForDegradedHealth() throws Exception {
        when(healthService.health()).thenReturn(new HealthResponse("degraded",
                Map.of("app", "up", "ollama", "down", "qdrant", "up"), Instant.now()));

        mockMvc.perform(get("/api/rag/health"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value("degraded"));
    }
}
