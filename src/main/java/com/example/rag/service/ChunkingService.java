package com.example.rag.service;

import com.example.rag.config.RagProperties;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ChunkingService {

    private final RagProperties properties;

    public ChunkingService(RagProperties properties) {
        this.properties = properties;
    }

    public List<TextChunk> chunk(RawDocument document) {
        String text = normalize(document.text());
        if (text.isBlank()) {
            return List.of();
        }

        List<TextChunk> chunks = new ArrayList<>();
        int start = 0;
        int index = 0;

        while (start < text.length()) {
            int end = Math.min(start + properties.chunkSize(), text.length());
            int adjustedEnd = adjustEndToBoundary(text, start, end);
            if (adjustedEnd <= start) {
                adjustedEnd = end;
            }

            String chunkText = text.substring(start, adjustedEnd).trim();
            if (!chunkText.isBlank()) {
                chunks.add(new TextChunk(document.source() + "#chunk-" + index, document.source(), index, chunkText));
                index++;
            }

            if (adjustedEnd >= text.length()) {
                break;
            }

            int nextStart = Math.max(0, adjustedEnd - properties.chunkOverlap());
            if (nextStart <= start) {
                nextStart = adjustedEnd;
            }
            start = nextStart;
        }

        return chunks;
    }

    private int adjustEndToBoundary(String text, int start, int end) {
        if (end == text.length()) {
            return end;
        }

        int minEnd = start + Math.max(1, properties.chunkSize() / 2);
        int paragraphBoundary = text.lastIndexOf("\n\n", end);
        if (paragraphBoundary >= minEnd) {
            return paragraphBoundary;
        }

        int sentenceBoundary = text.lastIndexOf(". ", end);
        if (sentenceBoundary >= minEnd) {
            return sentenceBoundary + 1;
        }

        int whitespaceBoundary = text.lastIndexOf(' ', end);
        if (whitespaceBoundary >= minEnd) {
            return whitespaceBoundary;
        }

        return end;
    }

    private String normalize(String text) {
        return text == null ? "" : text.replace("\r\n", "\n").replace('\r', '\n').trim();
    }
}
