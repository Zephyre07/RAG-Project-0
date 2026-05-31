package com.example.rag.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.rag.config.RagProperties;
import com.example.rag.model.HealthResponse;
import com.example.rag.service.HealthService;
import java.net.URI;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers(disabledWithoutDocker = true)
class QdrantHealthServiceIT {

    @Container
    static final GenericContainer<?> qdrant = new GenericContainer<>("qdrant/qdrant:v1.15.4")
            .withExposedPorts(6333);

    @Test
    void reportsQdrantAsUp() {
        URI qdrantUri = URI.create("http://localhost:" + qdrant.getMappedPort(6333));
        RagProperties properties = new RagProperties(Path.of("data/docs"), 900, 150, 5,
                "test_collection", qdrantUri);
        MockEnvironment environment = new MockEnvironment()
                .withProperty("spring.ai.ollama.base-url", "http://127.0.0.1:1");

        HealthResponse health = new HealthService(properties, RestClient.builder(), environment).health();

        assertThat(health.dependencies().get("qdrant")).isEqualTo("up");
    }
}
