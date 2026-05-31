package com.example.rag.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.example.rag.config.RagProperties;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;

class DocumentIngestionServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void returnsEmptyResponseWhenDocsFolderHasNoSupportedFiles() {
        VectorStore vectorStore = org.mockito.Mockito.mock(VectorStore.class);
        DocumentIngestionService service = service(vectorStore);

        var response = service.ingest();

        assertThat(response.filesRead()).isZero();
        assertThat(response.chunksIndexed()).isZero();
        assertThat(response.sources()).isEmpty();
        assertThat(response.traceId()).isNotBlank();
        verify(vectorStore, never()).add(anyList());
    }

    @Test
    void indexesChunksWhenDocumentsExist() throws Exception {
        Files.writeString(tempDir.resolve("notes.md"), "This project uses Qdrant and Ollama for local RAG.");
        VectorStore vectorStore = org.mockito.Mockito.mock(VectorStore.class);
        DocumentIngestionService service = service(vectorStore);

        var response = service.ingest();

        assertThat(response.filesRead()).isEqualTo(1);
        assertThat(response.chunksIndexed()).isEqualTo(1);
        assertThat(response.sources()).containsExactly("notes.md");
        ArgumentCaptor<List<Document>> documents = ArgumentCaptor.captor();
        verify(vectorStore).add(documents.capture());

        Document indexedDocument = documents.getValue().getFirst();
        assertThatCode(() -> UUID.fromString(indexedDocument.getId())).doesNotThrowAnyException();
        assertThat(indexedDocument.getMetadata()).containsEntry("chunkId", "notes.md#chunk-0");
    }

    private DocumentIngestionService service(VectorStore vectorStore) {
        RagProperties properties = new RagProperties(tempDir, 900, 150, 5,
                "test_collection", URI.create("http://localhost:6333"));
        DocumentReaderService reader = new DocumentReaderService();
        ChunkingService chunkingService = new ChunkingService(properties);
        return new DocumentIngestionService(properties, reader, chunkingService, vectorStore);
    }
}
