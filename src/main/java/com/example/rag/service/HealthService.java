package com.example.rag.service;

import com.example.rag.config.RagProperties;
import com.example.rag.model.HealthResponse;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class HealthService {

    private final RagProperties properties;
    private final RestClient restClient;
    private final String ollamaBaseUrl;

    public HealthService(
            RagProperties properties,
            RestClient.Builder restClientBuilder,
            org.springframework.core.env.Environment environment) {
        this.properties = properties;
        this.restClient = restClientBuilder.build();
        this.ollamaBaseUrl = environment.getProperty("spring.ai.ollama.base-url", "http://localhost:11434");
    }

    public HealthResponse health() {
        Map<String, String> dependencies = new LinkedHashMap<>();
        dependencies.put("app", "up");
        dependencies.put("ollama", ping(ollamaBaseUrl + "/api/tags"));
        dependencies.put("qdrant", ping(properties.qdrantRestUrl().resolve("/collections").toString()));

        boolean up = dependencies.values().stream().allMatch("up"::equals);
        return new HealthResponse(up ? "up" : "degraded", dependencies, Instant.now());
    }

    private String ping(String url) {
        try {
            HttpStatusCode status = restClient.get()
                    .uri(url)
                    .retrieve()
                    .toBodilessEntity()
                    .getStatusCode();
            return status.is2xxSuccessful() ? "up" : "down";
        } catch (RuntimeException ex) {
            return "down";
        }
    }
}
