# RAGnarok

![Java](https://img.shields.io/badge/Java-21-007396?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.2.3-6DB33F?logo=springboot&logoColor=white)
![Gradle](https://img.shields.io/badge/Gradle-8.6-02303A?logo=gradle&logoColor=white)
![Qdrant](https://img.shields.io/badge/Qdrant-OSS-DC143C?logo=qdrant&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-336791?logo=postgresql&logoColor=white)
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
- [NVIDIA GPU Acceleration](#nvidia-gpu-acceleration)
- [Quick Start](#quick-start)
- [API Reference](#api-reference)
- [Configuration](#configuration)
- [Smart Chunking](#smart-chunking)
- [Hybrid Search](#hybrid-search)
- [Delete Flow](#delete-flow)
- [Project Structure](#project-structure)
- [Development](#development)

---

## Overview

RAGnarok implements the full RAG pipeline across three independent microservices:

1. **Ingest** — Upload a document (PDF, DOCX, TXT, …). The text is extracted, split into structure-aware chunks, embedded via Ollama, and stored as dense + sparse vectors in Qdrant. Metadata and chunk content are persisted in PostgreSQL.
2. **Query** — Ask a natural-language question. The question is embedded and used in a **hybrid search** (dense semantic + sparse keyword via BM42) against Qdrant with server-side Reciprocal Rank Fusion (RRF). The LLM generates a grounded answer from the top-K results.
3. **Delete** — Remove a document and all its associated data from every storage layer in a single API call.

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
        Qdrant[("🗄️ Qdrant\nDense + Sparse Vectors\n:6333 / :6334")]
        Postgres[("🐘 PostgreSQL\nDocument & Chunk Metadata\n:5432")]
        Ollama["🦙 Ollama\nEmbeddings + LLM\n:11434"]
    end

    Client -- "POST /api/documents\n(multipart upload)" --> IngestionSvc
    Client -- "DELETE /api/documents/{id}" --> IngestionSvc
    Client -- "POST /api/query\n{question}" --> RagnarokSvc

    IngestionSvc -- "embed chunks\n(nomic-embed-text)" --> Ollama
    IngestionSvc -- "upsert dense+sparse vectors\n(gRPC)" --> QdrantAfter
    IngestionSvc -- "persist metadata+content\n(JPA)" --> Postgres

    RagnarokSvc -- "embed query\n(nomic-embed-text)" --> Ollama
    RagnarokSvc -- "hybrid search + RRF\n(gRPC)" --> Qdrant
    RagnarokSvc -- "POST /api/generate\n{prompt, context}" --> LlmSvc

    LlmSvc -- "generate\n(llama3.2)" --> Ollama
```

### Data Flow

**Ingestion**
```
Document Upload
  → Text Extraction (Tika)
  → Smart Chunking (Paragraph → Sentence, with overlap)
  → For each chunk:
      ├─ Dense Embedding (Ollama nomic-embed-text)
      ├─ Sparse Embedding (BM42 tokenization)
      ├─ Upsert to Qdrant (named vectors: "dense" + "sparse")
      └─ Persist to PostgreSQL (document + chunk metadata)
```

**Query**
```
Question
  → Dense Embedding (Ollama)
  → Sparse Embedding (BM42 tokenization)
  → Qdrant Hybrid Search
      ├─ Prefetch top-N via dense vector
      ├─ Prefetch top-N via sparse vector
      └─ Fuse with RRF (server-side)
  → Top-K Chunks → Prompt Building → LLM (Ollama) → Answer
```

**Delete**
```
DELETE /api/documents/{documentId}
  → Delete vectors from Qdrant (filter by documentId)
  → Delete chunks from PostgreSQL
  → Delete document from PostgreSQL
```

---

## Services

### `ragnarok-service` — RAG Orchestrator (`:8080`)

The entry point for end users. Receives natural-language questions, embeds them via Ollama, executes a **hybrid search** (dense + sparse) against Qdrant with server-side RRF fusion, builds a RAG prompt from the top-K chunks, and delegates generation to the LLM service.

### `document-ingestion-service` — Ingestion Pipeline (`:8081`)

Accepts document uploads (any format supported by Apache Tika). Extracts text, applies **Smart Chunking** (structure-aware, sentence-level overlap), generates dense embeddings via Ollama and sparse BM42 vectors, persists both in Qdrant and stores metadata + chunk content in PostgreSQL. Also provides the `DELETE /api/documents/{id}` endpoint.

### `llm-service` — LLM Gateway (`:8082`)

Thin wrapper around Ollama's generation API. Accepts a prompt and optional context, forwards the request to Ollama, and returns the generated text. Unchanged from v1.

### `shared-lib` — Common Library

Shared DTOs (`DocumentChunk`, `QueryRequest`, `QueryResponse`, `GenerationRequest`, `GenerationResponse`), interfaces (`Chunker`, `RetrievalService`), utilities (`PromptBuilder`), and sparse vector support (`SparseVectorComputer`, `SparseEmbedding`) used across all services.

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.2.3 |
| Build | Gradle 8.6 (Multi-Module) |
| Vector Store | [Qdrant](https://qdrant.tech/) (Dense + Sparse/BM42, named vectors) |
| Metadata Store | PostgreSQL 16 (Spring Data JPA, Flyway) |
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
- **NVIDIA GPU** (optional, but strongly recommended — see [NVIDIA GPU Acceleration](#nvidia-gpu-acceleration))

---

## NVIDIA GPU Acceleration

By default Ollama runs on CPU, which causes high CPU load (3000–4000 % in `docker stats`) and slow inference. If you have an NVIDIA GPU, offloading to it reduces inference time from minutes to seconds and frees up CPU entirely.

The `docker-compose.yml` is already configured to request the GPU for the Ollama container. All that is needed is the **NVIDIA Container Toolkit** installed on the host.

### Step 1 — Verify your NVIDIA driver

```bash
nvidia-smi
```

You should see a table listing your GPU, driver version, and CUDA version. If this command fails, install the NVIDIA driver for your GPU before continuing.

### Step 2 — Install the NVIDIA Container Toolkit

```bash
curl -fsSL https://nvidia.github.io/libnvidia-container/gpgkey \
  | sudo gpg --dearmor -o /usr/share/keyrings/nvidia-container-toolkit-keyring.gpg

curl -s -L https://nvidia.github.io/libnvidia-container/stable/deb/nvidia-container-toolkit.list \
  | sed 's#deb https://#deb [signed-by=/usr/share/keyrings/nvidia-container-toolkit-keyring.gpg] https://#g' \
  | sudo tee /etc/apt/sources.list.d/nvidia-container-toolkit.list

sudo apt-get update
sudo apt-get install -y nvidia-container-toolkit
```

### Step 3 — Configure Docker and restart the daemon

```bash
sudo nvidia-ctk runtime configure --runtime=docker
sudo systemctl restart docker
```

### Step 4 — Verify Docker can see the GPU

```bash
docker run --rm --gpus all nvidia/cuda:12.0-base-ubuntu22.04 nvidia-smi
```

This should print the same GPU table as in Step 1.

### Step 5 — Start RAGnarok normally

```bash
./scripts/start.sh
```

No further configuration is required. The `ollama` service in `docker-compose.yml` already contains:

```yaml
deploy:
  resources:
    reservations:
      devices:
        - driver: nvidia
          count: all
          capabilities: [gpu]
```

### Step 6 — Confirm Ollama is using the GPU

```bash
docker compose -f docker/docker-compose.yml logs ollama | grep -i "cuda\|gpu\|nvidia"
```

A successful GPU-enabled startup produces a log line similar to:

```
msg="inference compute" id=GPU-xxxxxxxx library=cuda compute=8.6 driver=12.4 name="NVIDIA GeForce RTX ..." total="8.0 GiB" available="7.8 GiB"
```

### Performance comparison

| Mode | Embedding (per chunk) | LLM generation (per query) |
|---|---|---|
| CPU only | ~2–5 s | ~60–120 s |
| NVIDIA GPU (RTX 3000+) | ~0.05 s | ~3–8 s |

> **Note:** Models are stored in the `ollama_data` Docker volume and persist across restarts. You only need to `ollama pull` them once regardless of GPU mode.

---

## Quick Start

### 1. Clone the repository

```bash
git clone https://github.com/your-org/ragnarok.git
cd ragnarok
```

### 2. Start the stack

```bash
./scripts/start.sh
```

This builds all JARs, starts every service (Qdrant, PostgreSQL, Ollama, llm-service, document-ingestion-service, ragnarok-service, admin-dashboard), waits for the infrastructure to become healthy, and automatically pulls the required Ollama models (`nomic-embed-text`, `llama3.2`) if they are not already present.

To stop the stack:

```bash
./scripts/stop.sh
```

### 4. Ingest a document

```bash
curl -X POST http://localhost:8081/api/documents \
  -F "file=@/path/to/your/document.pdf"
# → {"documentId": "550e8400-...", "message": "Document ingested successfully"}
```

### 5. Ask a question

```bash
curl -X POST http://localhost:8080/api/query \
  -H "Content-Type: application/json" \
  -d '{"question": "What is the main topic of the document?"}'
```

### 6. Delete a document

```bash
curl -X DELETE http://localhost:8081/api/documents/550e8400-...
# → {"documentId": "550e8400-...", "message": "Document deleted successfully"}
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
{ "question": "What are the key findings?" }
```

**Response**
```json
{
  "answer": "The key findings are ...",
  "question": "What are the key findings?",
  "relevantChunks": [
    { "id": "...", "content": "...", "index": 0, "documentId": "...", "documentName": "report.pdf" }
  ]
}
```

### `document-ingestion-service`

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/documents` | Upload a document for ingestion |
| `DELETE` | `/api/documents/{documentId}` | Delete a document from all storages |
| `POST` | `/api/vector/search` | Search for similar chunks by query |
| `GET` | `/api/vector/count` | Get total number of stored vectors |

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
| `ingestion.smart-chunking.max-chunk-size` | — | `1000` | Max characters per chunk |
| `ingestion.smart-chunking.overlap-sentences` | — | `1` | Sentences shared between adjacent chunks |
| `ingestion.top-k` | — | `5` | Default number of search results |
| `ingestion.qdrant.host` | `INGESTION_QDRANT_HOST` | `localhost` | Qdrant host |
| `ingestion.qdrant.port` | `INGESTION_QDRANT_PORT` | `6334` | Qdrant gRPC port |
| `ingestion.ollama.url` | `INGESTION_OLLAMA_URL` | `http://localhost:11434` | Ollama base URL |
| `ingestion.ollama.embedding-model` | — | `nomic-embed-text` | Embedding model name |
| `spring.datasource.url` | `INGESTION_POSTGRES_HOST/PORT/DB` | `localhost:5432/ragnarok` | PostgreSQL JDBC URL |
| `spring.datasource.username` | `INGESTION_POSTGRES_USER` | `ragnarok` | PostgreSQL user |
| `spring.datasource.password` | `INGESTION_POSTGRES_PASSWORD` | `ragnarok` | PostgreSQL password |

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

## Smart Chunking

The system uses **structure-aware chunking** instead of fixed-size character splitting:

1. **Paragraph split** — Text is split at blank lines (`\n\n`)
2. **Sentence split** — Paragraphs exceeding `maxChunkSize` are further split at sentence boundaries using Java's `BreakIterator.getSentenceInstance()`
3. **Overlap** — The last N sentences of each chunk are prepended to the next chunk to preserve context across boundaries

| Parameter | Default | Description |
|---|---|---|
| `max-chunk-size` | `1000` chars | Maximum characters per chunk |
| `overlap-sentences` | `1` | Number of sentences overlapping between adjacent chunks |

This avoids splitting mid-sentence and ensures that related information stays together, significantly improving retrieval quality compared to fixed-size chunking.

---

## Hybrid Search

Retrieval combines **dense semantic search** and **sparse keyword search** in a single Qdrant query:

| Component | Description |
|---|---|
| Dense vector | 768-dim embedding from `nomic-embed-text` (cosine similarity) |
| Sparse vector | BM42-style tokenization (TF-weighted, L2-normalized, 100k vocabulary) |
| Fusion | Reciprocal Rank Fusion (RRF, k=60) — executed server-side by Qdrant |
| Prefetch | Each sub-search retrieves `topK × 4` candidates before fusion |

Both vector types are stored as **named vectors** in Qdrant (`"dense"` and `"sparse"`) within the same collection and point, enabling atomic writes and deletes.

---

## Delete Flow

A document and all its data can be deleted via a single API call:

```
DELETE /api/documents/{documentId}
```

The delete is performed in this order to avoid orphaned data:

1. **Qdrant** — all points matching `documentId` in the payload (removes both dense and sparse vectors)
2. **PostgreSQL `chunks`** — all chunk records for the document
3. **PostgreSQL `documents`** — the document record itself

The entire operation is wrapped in a Spring `@Transactional` boundary for the database part. If Qdrant deletion fails, the transaction rolls back and no data is lost.

---

## PostgreSQL Schema

```sql
-- Document metadata
CREATE TABLE documents (
    id               VARCHAR(36)  PRIMARY KEY,
    filename         VARCHAR(512) NOT NULL,
    file_size        BIGINT       NOT NULL,
    mime_type        VARCHAR(255),
    chunk_count      INTEGER      NOT NULL,
    status           VARCHAR(50)  NOT NULL,
    upload_timestamp TIMESTAMP    NOT NULL,
    summary          TEXT                      -- AI-generated summary (nullable)
);

-- Chunk metadata + content (source of truth for rebuild)
CREATE TABLE chunks (
    id          VARCHAR(36) PRIMARY KEY,
    document_id VARCHAR(36) NOT NULL REFERENCES documents(id),
    chunk_index INTEGER     NOT NULL,
    content     TEXT        NOT NULL,
    created_at  TIMESTAMP   NOT NULL
);
```

Schema migrations are managed by **Flyway** and run automatically on service startup.

---

## Project Structure

```
ragnarok/
├── shared-lib/                         # Shared DTOs, interfaces, and utilities
│   └── src/main/java/de/ragnarok/shared/
│       ├── chunker/                    # Chunker interface
│       ├── dto/                        # DocumentChunk, QueryRequest, ...
│       ├── retrieval/                  # RetrievalService interface
│       ├── sparse/                     # SparseEmbedding, SparseVectorComputer
│       └── util/                       # PromptBuilder
│
├── document-ingestion-service/         # Document upload, indexing, deletion
│   └── src/main/java/de/ragnarok/ingestion/
│       ├── chunker/                    # SmartChunker (BreakIterator-based)
│       ├── client/                     # OllamaEmbeddingClient
│       ├── config/                     # IngestionProperties, IngestionConfig
│       ├── controller/                 # IngestionController (POST + DELETE)
│       ├── entity/                     # DocumentEntity, ChunkEntity (JPA)
│       ├── repository/                 # DocumentRepository, ChunkRepository
│       ├── service/                    # IngestionService, DeleteService
│       └── store/                      # VectorStorePort, QdrantVectorStore
│   └── src/main/resources/
│       └── db/migration/               # Flyway migrations (V1, V2)
│
├── ragnarok-service/                   # RAG orchestration + hybrid search
│   └── src/main/java/de/ragnarok/ragnarok/
│       ├── client/                     # QdrantVectorSearchClient (Hybrid+RRF)
│       │                               # OllamaEmbeddingClient, RestLlmClient
│       ├── config/                     # RagnarokProperties, RagnarokConfig
│       ├── controller/                 # QueryController
│       └── service/                    # QueryService
│
├── llm-service/                        # LLM generation gateway (unchanged)
│   └── src/main/java/de/ragnarok/llm/
│       ├── client/                     # OllamaLlmClient
│       ├── config/                     # LlmProperties, LlmConfig
│       ├── controller/                 # LlmController
│       └── service/                    # LlmService
│
├── admin-dashboard/                    # Angular 17 admin UI (port 4200)
│   ├── src/app/
│   │   ├── core/                       # Models + services (DocumentService, HealthService, QueryService)
│   │   └── features/                   # Dashboard, Documents (list/upload/delete), Query Playground
│   ├── nginx.conf                      # Reverse-proxies /api/* to backend services
│   └── package.json
│
├── docker/
│   ├── docker-compose.yml              # Qdrant, PostgreSQL, Ollama, all services + admin-dashboard
│   ├── admin-dashboard/Dockerfile      # Node 20 build → nginx:alpine serve
│   ├── ingestion-service/Dockerfile
│   ├── ragnarok-service/Dockerfile
│   └── llm-service/Dockerfile
│
├── scripts/
│   ├── start.sh                        # Build JARs, start stack, pull Ollama models
│   └── stop.sh                         # docker compose down (volumes preserved)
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

Start all infrastructure first, then each service:

```bash
# Qdrant
docker run -p 6333:6333 -p 6334:6334 qdrant/qdrant

# PostgreSQL
docker run -p 5432:5432 \
  -e POSTGRES_DB=ragnarok \
  -e POSTGRES_USER=ragnarok \
  -e POSTGRES_PASSWORD=ragnarok \
  postgres:16

# Ollama
docker run -p 11434:11434 ollama/ollama
docker exec <ollama-container> ollama pull nomic-embed-text
docker exec <ollama-container> ollama pull llama3.2

# Services (separate terminals)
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
