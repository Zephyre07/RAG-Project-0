package com.example.rag.model;

import java.time.Instant;
import java.util.Map;

public record HealthResponse(String status, Map<String, String> dependencies, Instant checkedAt) {
}
