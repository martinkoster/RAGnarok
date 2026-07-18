# RAGnarok — Claude Development Guide

## Project Overview

RAGnarok is a Retrieval-Augmented Generation (RAG) system built as a Java microservice architecture. It ingests documents, stores them as hybrid vector embeddings, and answers natural-language queries by combining semantic search with an LLM.

## Architecture

Four Gradle modules, each a self-contained Spring Boot service (or shared library):

| Module | Port | Responsibility |
|---|---|---|
| `shared-lib` | — | Shared DTOs, interfaces (`Chunker`, `RetrievalService`), utilities |
| `document-ingestion-service` | 8081 | File upload, text extraction, chunking, embedding, storage |
| `ragnarok-service` | 8080 | Hybrid search, RAG query orchestration |
| `llm-service` | 8082 | Ollama LLM proxy |

## Tech Stack

### Language & Runtime
- **Java 21** (LTS)
- **Gradle** (multi-module build, `build.gradle` at root + per-module)

### Frameworks & Libraries
- **Spring Boot 3.2.3** — web, JPA, actuator
- **Lombok** — `@Builder`, `@RequiredArgsConstructor`, `@Getter`/`@Setter` on config classes
- **SpringDoc OpenAPI 2.3.0** — Swagger UI at `/swagger-ui.html`, API docs at `/api-docs`
- **Apache Tika 2.9.1** — text extraction from uploaded documents

### Vector Store
- **Qdrant** (gRPC client 1.12.0, port 6334)
- Collection uses **named vectors**: `dense` (Cosine, 768 dims) + `sparse` (dot product)
- **Hybrid search** via Qdrant `QueryPoints` with two `PrefetchQuery` entries (dense + sparse) fused by **RRF** (Reciprocal Rank Fusion)
- Prefetch limit = `topK × 4`

### Embedding
- **Ollama** with model **`nomic-embed-text`** (768 dimensions)
- Sparse embeddings computed locally via `SparseVectorComputer` (TF-based, L2-normalized, hash-bucketed into 100 000-dim vocabulary)

### LLM
- **Ollama** with model **`llama3.2`** (served via `llm-service`, called over REST)

### Persistence
- **PostgreSQL** — stores `documents` and `chunks` tables (production)
- **Flyway** — schema migrations under `src/main/resources/db/migration/`
- **H2 in-memory** — used exclusively in tests (configured in `src/test/resources/application.yml`)
- JPA/Hibernate with `ddl-auto: validate` in production

### Observability
- **Spring Actuator** — `/actuator/health`, `/actuator/info`, `/actuator/metrics`
- **SonarQube** — static analysis (`sonar.projectKey=ragnarok`)
- **JaCoCo** — test coverage reports (XML + HTML), generated after every test run

## Test-Driven Development

**A feature is only considered done when it has passing tests.** Do not mark work complete, suggest a commit, or move to the next task while tests are missing or failing.

### Workflow
1. Write the test first (or alongside the implementation for new code)
2. Implement until the test passes
3. Verify coverage meets the threshold before considering the task done
4. Run the full test suite of the affected module before finishing

### Required Coverage
**Minimum 80% line coverage** per module, enforced via JaCoCo. Do not write code that cannot be tested. If a class is genuinely untestable (e.g., infrastructure wiring in `@Configuration`), acknowledge this explicitly.

### Test Structure

| Layer | Approach | Annotations |
|---|---|---|
| Unit — pure logic | JUnit 5 + Mockito + AssertJ | `@ExtendWith(MockitoExtension.class)` |
| Unit — Spring service | Mockito only, construct manually | avoid `@SpringBootTest` for speed |
| Integration — DB | H2 in-memory, Flyway disabled | `@SpringBootTest`, test `application.yml` |
| Integration — controller | `MockMvc` or `@SpringBootTest` | full slice or web layer |

### Test Conventions
- Test class names: `<Subject>Test` for unit, `<Subject>IntegrationTest` for integration
- Use **AssertJ** (`assertThat(...)`) — never raw JUnit assertions
- Use **Mockito** `inOrder()` when call sequence matters (see `DeleteServiceTest`)
- Test method names: `should<ExpectedBehavior>[When<Condition>]` in camelCase
- Arrange / Act / Assert sections separated by blank lines with comments
- Do not use `@InjectMocks` unless the class has no meaningful constructor; prefer explicit construction for clarity
- Mock only what is necessary; avoid over-specification

### Running Tests
```bash
# Single module
./gradlew :ragnarok-service:test

# All modules
./gradlew test

# With coverage report
./gradlew test jacocoTestReport
# Reports: build/reports/jacoco/test/html/index.html
```

## Code Conventions

### General
- All production code in `src/main/java/de/ragnarok/<module>/`
- Package structure per module: `client`, `config`, `controller`, `entity`, `exception`, `repository`, `service`, `store`
- `shared-lib` packages: `chunker`, `dto`, `retrieval`, `sparse`, `util`
- Use `final` on all parameters and local variables
- Use `private static final Logger log = LoggerFactory.getLogger(...)` — never Lombok `@Slf4j`
- Interfaces go in `shared-lib` when they cross service boundaries

### Spring Beans
- Prefer constructor injection (via `@RequiredArgsConstructor`) over field injection
- Non-Spring classes that need Spring wiring are instantiated as `@Bean` methods in `@Configuration` classes — not annotated with `@Component` (e.g., `QdrantVectorStore`, `QdrantVectorSearchClient`, `HybridRetrievalService`)
- Configuration properties via `@ConfigurationProperties` classes, not `@Value`

### Entities & Persistence
- Use `@Builder` + `@NoArgsConstructor(access = PROTECTED)` + `@AllArgsConstructor(access = PRIVATE)` on JPA entities
- Schema changes via Flyway migration scripts only — never change `ddl-auto`
- Repository custom queries use method naming conventions; add `@Query` only when needed

### Error Handling
- Domain-specific exceptions (e.g., `DocumentProcessingException`, `QueryException`) — extend `RuntimeException`
- `@RestControllerAdvice` with `GlobalExceptionHandler` per service
- Wrap external client failures (Qdrant, Ollama) with descriptive `IllegalStateException` or domain exception

### DTOs
- Use Java `record` types for all DTOs (immutable by default)
- All shared DTOs live in `shared-lib/src/main/java/de/ragnarok/shared/dto/`

## Key Design Decisions

- **Hybrid search over pure dense search** — sparse (TF hash) + dense (nomic-embed-text) fused by RRF gives better recall for keyword-heavy queries
- **`RetrievalService` in shared-lib** — the canonical retrieval abstraction; `QueryService` depends on it, not on `VectorSearchClient` directly. `HybridRetrievalService` bridges the two
- **Dual storage** — Qdrant holds vectors + payload for search; PostgreSQL holds structured metadata for management (list, delete, audit)
- **Delete order** — always Qdrant first, then chunks, then document (enforced transactionally in `DeleteService`)
- **SmartChunker** — sentence-aware chunking via `BreakIterator`; configurable `maxChunkSize` (default 1000 chars) and `overlapSentences` (default 1)

## Environment Variables

| Variable | Default | Used by |
|---|---|---|
| `RAGNAROK_LLM_SERVICE_URL` | `http://localhost:8082` | ragnarok-service |
| `RAGNAROK_QDRANT_HOST` | `localhost` | ragnarok-service |
| `RAGNAROK_QDRANT_PORT` | `6334` | ragnarok-service |
| `RAGNAROK_OLLAMA_URL` | `http://localhost:11434` | ragnarok-service |
| `INGESTION_POSTGRES_HOST` | `localhost` | document-ingestion-service |
| `INGESTION_POSTGRES_PORT` | `5432` | document-ingestion-service |
| `INGESTION_POSTGRES_DB` | `ragnarok` | document-ingestion-service |
| `INGESTION_POSTGRES_USER` | `ragnarok` | document-ingestion-service |
| `INGESTION_POSTGRES_PASSWORD` | `ragnarok` | document-ingestion-service |
| `INGESTION_QDRANT_HOST` | `localhost` | document-ingestion-service |
| `INGESTION_OLLAMA_URL` | `http://localhost:11434` | document-ingestion-service |
| `LLM_OLLAMA_URL` | `http://localhost:11434` | llm-service |
| `LLM_MODEL` | `llama3.2` | llm-service |
