package com.example.rag.model;

import java.util.List;

public record IngestResponse(int filesRead, int chunksIndexed, List<String> sources, String traceId) {
}
