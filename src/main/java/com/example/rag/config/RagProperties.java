package com.example.rag.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.nio.file.Path;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "rag")
public record RagProperties(
        @NotNull Path docsPath,
        @Min(100) int chunkSize,
        @Min(0) int chunkOverlap,
        @Min(1) @Max(20) int topK,
        @NotBlank String collectionName,
        @NotNull URI qdrantRestUrl) {

    public RagProperties {
        if (chunkOverlap >= chunkSize) {
            throw new IllegalArgumentException("rag.chunk-overlap must be smaller than rag.chunk-size");
        }
    }
}
