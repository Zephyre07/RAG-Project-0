package com.example.rag.service;

import com.example.rag.config.RagProperties;
import com.example.rag.model.Citation;
import com.example.rag.model.QueryRequest;
import com.example.rag.model.QueryResponse;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

@Service
public class RagQueryService {

    private final RagProperties properties;
    private final VectorStore vectorStore;
    private final AnswerGenerator answerGenerator;

    public RagQueryService(RagProperties properties, VectorStore vectorStore, AnswerGenerator answerGenerator) {
        this.properties = properties;
        this.vectorStore = vectorStore;
        this.answerGenerator = answerGenerator;
    }

    public QueryResponse query(QueryRequest request) {
        String traceId = UUID.randomUUID().toString();
        int topK = request.topK() == null ? properties.topK() : request.topK();

        List<Document> matches;
        try {
            matches = vectorStore.similaritySearch(SearchRequest.builder()
                    .query(request.question())
                    .topK(topK)
                    .similarityThresholdAll()
                    .build());
        } catch (RuntimeException ex) {
            throw new RagServiceUnavailableException(
                    "Unable to search Qdrant or generate the query embedding.", ex);
        }

        if (matches == null || matches.isEmpty()) {
            return QueryResponse.insufficientInformation(traceId);
        }

        List<TextChunk> chunks = matches.stream().map(this::toTextChunk).toList();
        String answer;
        try {
            answer = answerGenerator.generate(request.question(), chunks);
        } catch (RuntimeException ex) {
            throw new RagServiceUnavailableException("Unable to generate an answer with Ollama.", ex);
        }

        List<Citation> citations = matches.stream().map(this::toCitation).toList();
        return new QueryResponse(answer, citations, traceId);
    }

    private TextChunk toTextChunk(Document document) {
        Map<String, Object> metadata = document.getMetadata();
        String source = metadataValue(metadata, "source", "unknown");
        String chunkId = metadataValue(metadata, "chunkId", document.getId());
        int chunkIndex = metadataInt(metadata, "chunkIndex", 0);
        return new TextChunk(chunkId, source, chunkIndex, document.getText());
    }

    private Citation toCitation(Document document) {
        Map<String, Object> metadata = document.getMetadata();
        String source = metadataValue(metadata, "source", "unknown");
        String chunkId = metadataValue(metadata, "chunkId", document.getId());
        return new Citation(source, chunkId, document.getScore());
    }

    private String metadataValue(Map<String, Object> metadata, String key, String fallback) {
        Object value = metadata.get(key);
        return value == null ? fallback : value.toString();
    }

    private int metadataInt(Map<String, Object> metadata, String key, int fallback) {
        Object value = metadata.get(key);
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String text) {
            try {
                return Integer.parseInt(text);
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }
}
