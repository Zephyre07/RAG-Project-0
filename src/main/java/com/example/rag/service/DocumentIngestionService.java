package com.example.rag.service;

import com.example.rag.config.RagProperties;
import com.example.rag.model.IngestResponse;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

@Service
public class DocumentIngestionService {

    private final RagProperties properties;
    private final DocumentReaderService documentReaderService;
    private final ChunkingService chunkingService;
    private final VectorStore vectorStore;

    public DocumentIngestionService(
            RagProperties properties,
            DocumentReaderService documentReaderService,
            ChunkingService chunkingService,
            VectorStore vectorStore) {
        this.properties = properties;
        this.documentReaderService = documentReaderService;
        this.chunkingService = chunkingService;
        this.vectorStore = vectorStore;
    }

    public IngestResponse ingest() {
        String traceId = UUID.randomUUID().toString();
        List<RawDocument> rawDocuments = documentReaderService.readDocuments(properties.docsPath());
        List<TextChunk> chunks = rawDocuments.stream()
                .flatMap(document -> chunkingService.chunk(document).stream())
                .toList();

        if (!chunks.isEmpty()) {
            try {
                vectorStore.add(chunks.stream().map(this::toSpringAiDocument).toList());
            } catch (RuntimeException ex) {
                throw new RagServiceUnavailableException(
                        "Unable to index documents in Qdrant or generate embeddings.", ex);
            }
        }

        List<String> sources = rawDocuments.stream().map(RawDocument::source).distinct().toList();
        return new IngestResponse(rawDocuments.size(), chunks.size(), sources, traceId);
    }

    private Document toSpringAiDocument(TextChunk chunk) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("source", chunk.source());
        metadata.put("chunkId", chunk.chunkId());
        metadata.put("chunkIndex", chunk.index());

        return Document.builder()
                .id(stablePointId(chunk.chunkId()))
                .text(chunk.text())
                .metadata(metadata)
                .build();
    }

    private String stablePointId(String chunkId) {
        return UUID.nameUUIDFromBytes(chunkId.getBytes(StandardCharsets.UTF_8)).toString();
    }
}
