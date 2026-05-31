package com.example.rag.model;

import java.time.Instant;

public record ErrorResponse(String message, String traceId, Instant timestamp) {
}
