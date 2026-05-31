package com.example.rag.model;

import java.util.List;

public record QueryResponse(String answer, List<Citation> citations, String traceId) {

    public static QueryResponse insufficientInformation(String traceId) {
        return new QueryResponse(
                "I don't have enough information in the indexed documents.",
                List.of(),
                traceId);
    }
}
