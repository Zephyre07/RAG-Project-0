package com.example.rag.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.example.rag.config.RagProperties;
import com.example.rag.model.QueryRequest;
import java.net.URI;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

class RagQueryServiceTest {

    private final RagProperties properties = new RagProperties(Path.of("data/docs"), 900, 150, 5,
            "test_collection", URI.create("http://localhost:6333"));

    @Test
    void returnsInsufficientInformationWhenNoChunksAreFound() {
        VectorStore vectorStore = org.mockito.Mockito.mock(VectorStore.class);
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of());
        RagQueryService service = new RagQueryService(properties, vectorStore, (question, chunks) -> "unused");

        var response = service.query(new QueryRequest("What is indexed?", null));

        assertThat(response.answer()).isEqualTo("I don't have enough information in the indexed documents.");
        assertThat(response.citations()).isEmpty();
        assertThat(response.traceId()).isNotBlank();
    }

    @Test
    void returnsAnswerWithCitationsWhenChunksAreFound() {
        VectorStore vectorStore = org.mockito.Mockito.mock(VectorStore.class);
        Document document = Document.builder()
                .id("notes.md#chunk-0")
                .text("Qdrant stores vectors.")
                .metadata(Map.of("source", "notes.md", "chunkId", "notes.md#chunk-0", "chunkIndex", 0))
                .score(0.91)
                .build();
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of(document));
        RagQueryService service = new RagQueryService(properties, vectorStore,
                (question, chunks) -> "Qdrant stores vectors. Source: notes.md");

        var response = service.query(new QueryRequest("What stores vectors?", null));

        assertThat(response.answer()).contains("Qdrant stores vectors");
        assertThat(response.citations()).singleElement().satisfies(citation -> {
            assertThat(citation.source()).isEqualTo("notes.md");
            assertThat(citation.chunkId()).isEqualTo("notes.md#chunk-0");
            assertThat(citation.score()).isEqualTo(0.91);
        });
    }

    @Test
    void wrapsVectorStoreFailuresAsServiceUnavailable() {
        VectorStore vectorStore = org.mockito.Mockito.mock(VectorStore.class);
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenThrow(new RuntimeException("qdrant down"));
        RagQueryService service = new RagQueryService(properties, vectorStore, (question, chunks) -> "unused");

        assertThatThrownBy(() -> service.query(new QueryRequest("What is indexed?", null)))
                .isInstanceOf(RagServiceUnavailableException.class)
                .hasMessageContaining("Unable to search Qdrant");
    }

    @Test
    void wrapsAnswerGenerationFailuresAsServiceUnavailable() {
        VectorStore vectorStore = org.mockito.Mockito.mock(VectorStore.class);
        Document document = Document.builder()
                .id("notes.md#chunk-0")
                .text("Ollama generates answers.")
                .metadata(Map.of("source", "notes.md", "chunkId", "notes.md#chunk-0", "chunkIndex", 0))
                .build();
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of(document));
        RagQueryService service = new RagQueryService(properties, vectorStore, (question, chunks) -> {
            throw new RuntimeException("ollama down");
        });

        assertThatThrownBy(() -> service.query(new QueryRequest("Who generates answers?", null)))
                .isInstanceOf(RagServiceUnavailableException.class)
                .hasMessageContaining("Unable to generate an answer with Ollama");
    }
}
