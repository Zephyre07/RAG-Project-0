# Project 0: Basic Java RAG

Spring Boot RAG service that reads local documents, stores embeddings in Qdrant, and answers questions with a local Ollama chat model.

## Requirements

- Java 21
- Maven 3.9+
- Docker
- Ollama running on `http://localhost:11434`

## Local Setup

```powershell
docker compose up -d qdrant
ollama pull qwen3:4b
ollama pull embeddinggemma
```

Add `.txt`, `.md`, or `.pdf` files to `data/docs`, then start the app:

```powershell
mvn spring-boot:run
```

Ingest documents:

```powershell
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/rag/ingest
```

Ask a question:

```powershell
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/rag/query `
  -ContentType 'application/json' `
  -Body '{"question":"What do the indexed documents say about the topic?"}'
```

Check dependencies:

```powershell
Invoke-RestMethod http://localhost:8080/api/rag/health
```

## Configuration

Defaults can be overridden with environment variables:

- `OLLAMA_BASE_URL`
- `OLLAMA_CHAT_MODEL`
- `OLLAMA_EMBED_MODEL`
- `QDRANT_HOST`
- `QDRANT_GRPC_PORT`
- `QDRANT_REST_URL`
- `QDRANT_COLLECTION_NAME`

Default chat model: `qwen3:4b`

Default embedding model: `embeddinggemma`
