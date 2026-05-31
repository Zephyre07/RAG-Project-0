package com.example.rag.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.rag.config.RagProperties;
import java.net.URI;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ChunkingServiceTest {

    @Test
    void chunksTextWithOverlap() {
        RagProperties properties = new RagProperties(Path.of("data/docs"), 120, 20, 5,
                "test_collection", URI.create("http://localhost:6333"));
        ChunkingService chunkingService = new ChunkingService(properties);
        String text = "A".repeat(100) + " " + "B".repeat(100) + " " + "C".repeat(100);

        var chunks = chunkingService.chunk(new RawDocument("sample.md", text));

        assertThat(chunks).hasSizeGreaterThan(1);
        assertThat(chunks.getFirst().chunkId()).isEqualTo("sample.md#chunk-0");
        assertThat(chunks.get(1).text()).contains("B");
    }
}
