package com.example.rag.api;

import com.example.rag.model.HealthResponse;
import com.example.rag.model.IngestResponse;
import com.example.rag.model.QueryRequest;
import com.example.rag.model.QueryResponse;
import com.example.rag.service.DocumentIngestionService;
import com.example.rag.service.HealthService;
import com.example.rag.service.RagQueryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rag")
public class RagController {

    private final DocumentIngestionService documentIngestionService;
    private final RagQueryService ragQueryService;
    private final HealthService healthService;

    public RagController(
            DocumentIngestionService documentIngestionService,
            RagQueryService ragQueryService,
            HealthService healthService) {
        this.documentIngestionService = documentIngestionService;
        this.ragQueryService = ragQueryService;
        this.healthService = healthService;
    }

    @PostMapping("/ingest")
    public IngestResponse ingest() {
        return documentIngestionService.ingest();
    }

    @PostMapping("/query")
    public QueryResponse query(@Valid @RequestBody QueryRequest request) {
        return ragQueryService.query(request);
    }

    @GetMapping("/health")
    public ResponseEntity<HealthResponse> health() {
        HealthResponse health = healthService.health();
        HttpStatus status = "up".equals(health.status()) ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE;
        return ResponseEntity.status(status).body(health);
    }
}
