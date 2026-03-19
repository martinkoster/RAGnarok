# RAGnarok

![Java](https://img.shields.io/badge/Java-21-007396?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.2.3-6DB33F?logo=springboot&logoColor=white)
![Gradle](https://img.shields.io/badge/Gradle-8.6-02303A?logo=gradle&logoColor=white)
![Qdrant](https://img.shields.io/badge/Qdrant-OSS-DC143C?logo=qdrant&logoColor=white)
![Ollama](https://img.shields.io/badge/Ollama-llama3.2-000000?logo=ollama&logoColor=white)
![License](https://img.shields.io/badge/License-Apache_2.0-blue)

> A fully offline, self-hosted **Retrieval-Augmented Generation (RAG)** system built with Java 21 and Spring Boot. Upload documents, ask questions, get answers grounded in your own data — no external APIs, no data leaving your infrastructure.

---

## Table of Contents

- [Overview](#overview)
- [Architecture](#architecture)
- [Services](#services)
- [Tech Stack](#tech-stack)
- [Prerequisites](#prerequisites)
- [Quick Start](#quick-start)
- [API Reference](#api-reference)
- [Configuration](#configuration)
- [Project Structure](#project-structure)
- [Development](#development)

---

## Overview

RAGnarok implements the full RAG pipeline across three independent microservices:

1. **Ingest** — Upload a document (PDF, DOCX, TXT, …). The text is extracted, split into chunks, embedded via Ollama, and stored in Qdrant.
2. **Query** — Ask a natural-language question. The question is embedded, semantically similar chunks are retrieved from Qdrant, and the LLM generates a grounded answer.

Everything runs locally via Docker. No OpenAI, no external vector DB, no cloud dependencies.

---

## Architecture

```mermaid
graph TB
    Client(["👤 Client"])

    subgraph RAGnarok Services
        direction TB
        RagnarokSvc["🔮 ragnarok-service\nRAG Orchestrator\n:8080"]
        IngestionSvc["📥 document-ingestion-service\nIngestion Pipeline\n:8081"]
        LlmSvc["🤖 llm-service\nLLM Gateway\n:8082"]
    end

    subgraph Infrastructure
        direction TB
        Qdrant[("🗄️ Qdrant\nVector Store\n:6333 / :6334")]
        Ollama["🦙 Ollama\nEmbeddings + LLM\n:11434"]
    end

    Client -- "POST /api/documents\n(multipart upload)" --> IngestionSvc
    Client -- "POST /api/query\n{question}" --> RagnarokSvc

    IngestionSvc -- "embed chunks\n(nomic-embed-text)" --> Ollama
    IngestionSvc -- "upsert vectors\n(gRPC)" --> Qdrant

    RagnarokSvc -- "embed query\n(nomic-embed-text)" --> Ollama
    RagnarokSvc -- "similarity search\n(gRPC)" --> Qdrant
    RagnarokSvc -- "POST /api/generate\n{prompt, context}" --> LlmSvc

    LlmSvc -- "generate\n(llama3.2)" --> Ollama
```

### Data Flow

**Ingestion**
```
Document Upload → Text Extraction (Tika) → Chunking → Embedding (Ollama) → Vector Store (Qdrant)
```

**Query**
```
Question → Embedding (Ollama) → Similarity Search (Qdrant) → Prompt Building → LLM (Ollama) → Answer
```

---

## Services

### `ragnarok-service` — RAG Orchestrator (`:8080`)

The entry point for end users. Receives natural-language questions, embeds them via Ollama, retrieves the most semantically similar document chunks from Qdrant, builds a RAG prompt, and delegates generation to the LLM service.

### `document-ingestion-service` — Ingestion Pipeline (`:8081`)

Accepts document uploads (any format supported by Apache Tika). Extracts text, splits it into overlapping chunks, generates embeddings via Ollama, and persists them in Qdrant.

### `llm-service` — LLM Gateway (`:8082`)

Thin wrapper around Ollama's generation API. Accepts a prompt and optional context, forwards the request to Ollama, and returns the generated text. Decouples LLM backend details from the orchestrator.

### `shared-lib` — Common Library

Shared DTOs (`DocumentChunk`, `QueryRequest`, `QueryResponse`, `GenerationRequest`, `GenerationResponse`) and utilities (`ChunkingUtil`, `PromptBuilder`) used across all services.

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.2.3 |
| Build | Gradle 8.6 (Multi-Module) |
| Vector Store | [Qdrant](https://qdrant.tech/) (Apache 2.0, self-hosted) |
| LLM & Embeddings | [Ollama](https://ollama.com/) (`llama3.2`, `nomic-embed-text`) |
| Document Parsing | Apache Tika 2.9.1 |
| API Docs | SpringDoc OpenAPI 2.3.0 (Swagger UI) |
| Observability | Spring Actuator |
| Testing | JUnit 5, AssertJ, Mockito |
| Code Quality | JaCoCo, SonarQube |
| Containerisation | Docker, Docker Compose |

---

## Prerequisites

- [Docker](https://www.docker.com/) & Docker Compose
- At least **8 GB RAM** available for Docker (Ollama + LLM model)

---

## Quick Start

### 1. Clone the repository

```bash
git clone https://github.com/your-org/ragnarok.git
cd ragnarok
```

### 2. Start the stack

```bash
docker compose -f docker/docker-compose.yml up --build -d
```

### 3. Pull the required models

The Ollama container starts without models. Pull them once:

```bash
# Embedding model (~274 MB)
docker exec -it $(docker compose -f docker/docker-compose.yml ps -q ollama) ollama pull nomic-embed-text

# LLM (~2 GB)
docker exec -it $(docker compose -f docker/docker-compose.yml ps -q ollama) ollama pull llama3.2
```

### 4. Ingest a document

```bash
curl -X POST http://localhost:8081/api/documents \
  -F "file=@/path/to/your/document.pdf"
```

### 5. Ask a question

```bash
curl -X POST http://localhost:8080/api/query \
  -H "Content-Type: application/json" \
  -d '{"question": "What is the main topic of the document?"}'
```

---

## API Reference

All services expose a **Swagger UI** for interactive exploration:

| Service | Swagger UI |
|---|---|
| ragnarok-service | http://localhost:8080/swagger-ui.html |
| document-ingestion-service | http://localhost:8081/swagger-ui.html |
| llm-service | http://localhost:8082/swagger-ui.html |

### `ragnarok-service`

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/query` | Submit a question, receive a grounded answer |

**Request**
```json
{
  "question": "What are the key findings?"
}
```

**Response**
```json
{
  "answer": "The key findings are ...",
  "question": "What are the key findings?",
  "relevantChunks": [
    {
      "id": "...",
      "content": "...",
      "index": 0,
      "documentId": "...",
      "documentName": "report.pdf"
    }
  ]
}
```

### `document-ingestion-service`

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/documents` | Upload a document for ingestion |
| `POST` | `/api/vector/search` | Search for similar chunks by query |
| `GET` | `/api/vector/count` | Get total number of stored chunks |

### `llm-service`

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/generate` | Generate text from a prompt and optional context |

---

## Configuration

All services are configured via `application.yml` with environment variable overrides for Docker deployments.

### `document-ingestion-service`

| Property | Env Variable | Default | Description |
|---|---|---|---|
| `ingestion.chunk-size` | — | `512` | Token size per chunk |
| `ingestion.overlap` | — | `50` | Overlap between chunks |
| `ingestion.top-k` | — | `5` | Default number of search results |
| `ingestion.qdrant.host` | `INGESTION_QDRANT_HOST` | `localhost` | Qdrant host |
| `ingestion.qdrant.port` | `INGESTION_QDRANT_PORT` | `6334` | Qdrant gRPC port |
| `ingestion.ollama.url` | `INGESTION_OLLAMA_URL` | `http://localhost:11434` | Ollama base URL |
| `ingestion.ollama.embedding-model` | — | `nomic-embed-text` | Embedding model name |

### `ragnarok-service`

| Property | Env Variable | Default | Description |
|---|---|---|---|
| `ragnarok.llm-service-url` | `RAGNAROK_LLM_SERVICE_URL` | `http://localhost:8082` | LLM service base URL |
| `ragnarok.top-k` | — | `5` | Number of chunks retrieved per query |
| `ragnarok.qdrant.host` | `RAGNAROK_QDRANT_HOST` | `localhost` | Qdrant host |
| `ragnarok.qdrant.port` | `RAGNAROK_QDRANT_PORT` | `6334` | Qdrant gRPC port |
| `ragnarok.ollama.url` | `RAGNAROK_OLLAMA_URL` | `http://localhost:11434` | Ollama base URL |

### `llm-service`

| Property | Env Variable | Default | Description |
|---|---|---|---|
| `llm.ollama-url` | `LLM_OLLAMA_URL` | `http://localhost:11434` | Ollama base URL |
| `llm.model` | `LLM_MODEL` | `llama3.2` | Generation model name |

---

## Project Structure

```
ragnarok/
├── shared-lib/                         # Shared DTOs and utilities
│   └── src/main/java/de/ragnarok/shared/
│       ├── dto/                        # DocumentChunk, QueryRequest, ...
│       └── util/                       # ChunkingUtil, PromptBuilder
│
├── document-ingestion-service/         # Document upload & indexing
│   └── src/main/java/de/ragnarok/ingestion/
│       ├── client/                     # OllamaEmbeddingClient
│       ├── config/                     # IngestionProperties, IngestionConfig
│       ├── controller/                 # IngestionController, VectorStoreController
│       ├── service/                    # IngestionService, TextExtractionService
│       └── store/                      # VectorStorePort, QdrantVectorStore
│
├── ragnarok-service/                   # RAG orchestration
│   └── src/main/java/de/ragnarok/ragnarok/
│       ├── client/                     # OllamaEmbeddingClient, QdrantVectorSearchClient
│       │                               # LlmClient, RestLlmClient
│       ├── config/                     # RagnarokProperties, RagnarokConfig
│       ├── controller/                 # QueryController
│       └── service/                    # QueryService
│
├── llm-service/                        # LLM generation gateway
│   └── src/main/java/de/ragnarok/llm/
│       ├── client/                     # OllamaLlmClient
│       ├── config/                     # LlmProperties, LlmConfig
│       ├── controller/                 # LlmController
│       └── service/                    # LlmService
│
├── docker/
│   ├── docker-compose.yml
│   ├── ingestion-service/Dockerfile
│   ├── ragnarok-service/Dockerfile
│   └── llm-service/Dockerfile
│
├── build.gradle
└── settings.gradle
```

---

## Development

### Build & Test

```bash
./gradlew build
```

### Run locally (without Docker)

Start Qdrant and Ollama first, then run each service individually:

```bash
# Terminal 1 – Qdrant
docker run -p 6333:6333 -p 6334:6334 qdrant/qdrant

# Terminal 2 – Ollama
docker run -p 11434:11434 ollama/ollama
docker exec <ollama-container> ollama pull nomic-embed-text
docker exec <ollama-container> ollama pull llama3.2

# Terminal 3–5 – Services
./gradlew :llm-service:bootRun
./gradlew :document-ingestion-service:bootRun
./gradlew :ragnarok-service:bootRun
```

### Health Checks

```bash
curl http://localhost:8080/actuator/health
curl http://localhost:8081/actuator/health
curl http://localhost:8082/actuator/health
```

### Code Quality

```bash
./gradlew jacocoTestReport
./gradlew sonar
```

---

## License

This project is licensed under the [Apache License 2.0](LICENSE).
