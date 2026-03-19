# Projekt: RAGnarok (Java 21)

## Ziel

Erstelle ein Multi-Service-System zur Verarbeitung und Abfrage von Dokumenten mittels eines lokal laufenden LLM (OpenLLaMA). Das System darf KEINE externe API verwenden und muss vollständig offline lauffähig sein.

---

## Architektur

Das System besteht aus folgenden Services:

1. document-ingestion-service
2. ragnarok-service
3. llm-service
4. shared-lib (gemeinsame DTOs, Utils)

Optional:

* metadata-db
* api-gateway

```
                ┌──────────────────────┐
                │   Client (UI/API)    │
                └─────────┬────────────┘
                          │
                ┌─────────▼────────────┐
                │  ragnarok-service    │
                │  (RAG Orchestrator)  │
                └─────────┬────────────┘
                          │
        ┌─────────────────┼─────────────────┐
        │                 │                 │
┌───────▼───────┐ ┌──────▼────────┐ ┌──────▼─────────┐
│ Vector Store  │ │ llm-service   │ │ Metadata Store │
│ (Embeddings)  │ │ (OpenLLaMA)   │ │ (optional DB)  │
└───────────────┘ └───────────────┘ └───────────────┘
        ▲
        │
┌───────┴────────┐
│ Ingestion      │
│ Service        │
└────────────────┘
```

---

## Technologien

* Java 21
* Spring Boot
* Gradle (Multi-Module-Projekt)
* JUnit 5
* AssertJ (KEINE JUnit Assertions verwenden)
* SonarQube Integration

---
## Embeddings (Definition und Verwendung)

### Was sind Embeddings?

**Embeddings** sind numerische Vektoren (Listen von Zahlen), die Text in eine mathematische Form übersetzen.
Ein Embedding repräsentiert die **Bedeutung (Semantik)** eines Textes, nicht nur die Wörter selbst.

Beispiel:

* Text: "Der Zug hat Verspätung"
* Embedding: `[0.12, -0.98, 0.44, ...]`

Texte mit ähnlicher Bedeutung liegen im Vektorraum nah beieinander.

---

### Warum werden Embeddings benötigt?

Embeddings ermöglichen **semantische Suche**:

* Klassische Suche findet exakte Wörter
* Embedding-basierte Suche findet inhaltlich ähnliche Texte

Beispiel:

* Frage: "Warum kommt der Zug zu spät?"
* Gefunden wird auch: "Verspätung aufgrund technischer Störung"

---

### Verwendung im System

Embeddings werden in zwei zentralen Schritten verwendet:

#### 1. Ingestion (Dokumentenverarbeitung)

* Dokument wird in kleinere Teile (Chunks) zerlegt
* Für jeden Chunk wird ein Embedding erzeugt
* Speicherung im Vector Store

```text
Chunk → Embedding → Speicherung
```

#### 2. Query (Abfrage)

* Nutzerfrage wird in ein Embedding umgewandelt
* Ähnliche Chunks werden gesucht
* Diese Chunks werden als Kontext an das LLM übergeben

```text
Frage → Embedding → Ähnlichkeitssuche → Kontext → LLM
```

---

### Ähnlichkeitssuche

* Distanzmetriken im Vektorraum:

  * Cosine Similarity (empfohlen)
  * Euclidean Distance

Ziel: Finde die **Top-K ähnlichsten Chunks**

---

### Anforderungen im Projekt

* Embeddings müssen lokal erzeugt werden (keine externe API)
* Reproduzierbar und effizient speicherbar
* Embedding-Service muss austauschbar sein (Interface definieren, Implementierung später ersetzbar)

---

### Architektur-Anforderung

* Embeddings sind **zentrales Konzept im RAG-System**
* Der Vector Store speichert:

  * Embedding-Vektor
  * Referenz zum Original-Text (Chunk)

---

### Technische Hinweise (Implementierung)

* Dimensionen: typischerweise 384, 768 oder 1536
* Speicherung als `float[]` oder `List<Float>`
* Schnittstelle definieren:

```java
public interface EmbeddingClient {
    List<Float> createEmbedding(String text);
}
```

---

### Wichtig

Ohne Embeddings ist keine semantische Suche möglich.
Embeddings bilden die Grundlage dafür, dass das LLM relevante Informationen bekommt und korrekte Antworten liefern kann.

---

## Projektstruktur

root/
├── build.gradle
├── settings.gradle
├── document-ingestion-service/
├── ragnarok-service/
├── llm-service/
├── shared-lib/
└── docker/

---

## Anforderungen pro Service

### document-ingestion-service

Funktionen:

* REST Endpoint zum Hochladen von Dokumenten
* Extraktion von Text (Apache Tika)
* Chunking (konfigurierbar)
* Embedding-Client (Stub vorbereiten)
* Speicherung im Vector Store (API vorbereiten)

---

### ragnarok-service

Funktionen:

* REST Endpoint für Fragen
* Embedding der Query
* Retrieval aus Vector Store
* Aufbau eines Prompts
* Aufruf des LLM Service

---

### llm-service

Funktionen:

* REST Endpoint /generate
* Nimmt Prompt + Kontext entgegen
* Gibt generierte Antwort zurück
* Implementierung zunächst als Mock (später durch echtes Modell ersetzbar)

---

### shared-lib

* DTOs:

  * DocumentChunk
  * QueryRequest
  * QueryResponse
* Utilities:

  * Chunking
  * PromptBuilder

---

## Anforderungen an Codequalität

* Saubere Layered Architecture:

  * Controller
  * Service
  * Repository (falls notwendig)
* Constructor Injection (kein Field Injection)
* Logging mit SLF4J
* Exception Handling mit @ControllerAdvice

---

## Testing

* JUnit 5
* AssertJ (zwingend)
* Integrationstests für REST Endpoints

---

## Build & Tools

* Gradle Multi-Module Setup
* Plugins:

  * java
  * jacoco
  * sonar

---

## Docker

Erstelle Dockerfiles für:

* ingestion-service
* query-service
* llm-service

Optional:

* docker-compose.yml vorbereiten

---

## Erweiterbarkeit

* Embedding-Service später austauschbar
* Vector Store abstrahieren (Interface)
* LLM Service austauschbar

---

## Wichtig

* Keine externe API verwenden
* Alles lokal ausführbar
* Code soll sofort startbar sein (MVP)

---

## Optional (Bonus)

* Swagger/OpenAPI Integration
* Health Checks (Spring Actuator)
* Basic Auth vorbereiten

