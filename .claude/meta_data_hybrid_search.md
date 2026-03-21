# Change Specification: Erweiterung des bestehenden RAG-Systems

## Features: Metadata Persistence (PostgreSQL) + Smart Chunking + Hybrid Search

---

## 1. Kontext

Dieses Dokument beschreibt die Erweiterung eines **bestehenden RAG-Systems** mit folgenden bestehenden Komponenten:

### Bestehende Architektur (Ist-Zustand)

* document-ingestion-service
* ragnarok-service (rag-service)
* llm-service
* shared-lib
* Vector Store (Qdrant, Dense Embeddings)

### Bestehende Funktionalität

* Dokumente werden geparst
* Text wird in einfache Chunks zerlegt (fixe Größe)
* Embeddings werden erzeugt
* Speicherung im Vector Store
* ragnarok-service nutzt ausschließlich Vector Search
* Keine persistente Metadatenhaltung
* Keine Löschfunktion über alle Systeme hinweg

---

## 2. Ziel der Änderung

Das bestehende System wird erweitert um:

1. Persistente Metadatenhaltung (PostgreSQL)
2. Intelligentes Chunking (struktur-basiert)
3. Hybrid Search (Dense Vector + Sparse/BM42)
4. Vollständige Delete-Funktion (über alle Speicher hinweg)

---

## 3. Überblick Änderungen (High-Level)

| Bereich                    | Änderungstyp                    |
| -------------------------- | ------------------------------- |
| PostgreSQL                 | 🆕 Neu                          |
| Smart Chunking             | 🔄 Ersetzt bestehendes Chunking |
| Hybrid Search              | 🔄 Ersetzt reine Vector Search  |
| document-ingestion-service | 🔄 Stark erweitert              |
| rag-service                | 🔄 Erweitert                    |
| shared-lib                 | 🔄 Erweitert                    |
| llm-service                | ➖ Unverändert                   |

---

## 4. Architekturänderung

### Neu hinzugefügt

* PostgreSQL als persistente Datenbank (Dokument- und Chunk-Metadaten)
* Qdrant Sparse Vectors (BM42) für Keyword Search — kein separater Service

### Aktualisierte Architektur

```text
                ┌──────────────────────┐
                │   Client (API/UI)    │
                └─────────┬────────────┘
                          │
                ┌─────────▼────────────┐
                │     rag-service      │
                └─────────┬────────────┘
                          │
        ┌─────────────────┼──────────────────┐
        │                 │                  │
┌───────▼──────────────┐ ┌▼──────────────┐ ┌▼───────────────┐
│ Qdrant               │ │  llm-service  │ │ PostgreSQL DB  │
│ (Dense + Sparse/BM42)│ │               │ │ (Metadata)     │
└───────▲──────────────┘ └───────────────┘ └────────────────┘
        │
┌───────┴────────┐
│   ingestion-   │
│   service      │
└────────────────┘
```

### Hinweis zur Infrastruktur

* Qdrant übernimmt **beide** Suchfunktionen: Dense Search (bestehend) und Sparse/Keyword Search (neu)
* Named Vectors in Qdrant: `dense` (Embeddings) und `sparse` (BM42)
* PostgreSQL ist ausschließlich für Metadaten — kein Suchindex
* **Kein separater Keyword-Index-Service notwendig**
* **Keine Datenmigration:** System startet mit leerem Stand (blank start)

---

## 5. Änderungen pro Service

---

## 5.1 document-ingestion-service

### Änderungstyp: 🔄 Stark erweitert

---

### Bestehende Funktionalität

* Dokument parsen
* Chunking (einfach, fixe Zeichengröße)
* Embeddings erzeugen
* Speicherung im Vector Store (Dense only)

---

### Neue Anforderungen

#### 🆕 Neu

* Speicherung von Dokument-Metadaten in PostgreSQL
* Speicherung von Chunk-Metadaten (inkl. Content) in PostgreSQL
* Delete-Endpoint
* Sparse-Vektor-Speicherung in Qdrant (BM42)

---

#### 🔄 Geändert

* Chunking wird ersetzt durch Smart Chunking (struktur-basiert)
* Ingestion wird zu Multi-Storage-Prozess erweitert (PostgreSQL + Qdrant Dense + Qdrant Sparse)

---

### Neuer Ablauf

1. Dokument parsen (Apache Tika, unverändert)
2. Dokument-Metadaten in PostgreSQL speichern
3. Smart Chunking
4. Für jeden Chunk:
    * Embedding erzeugen (Dense Vector via Ollama)
    * Sparse Vector erzeugen (BM42 via Qdrant)
    * Speicherung in PostgreSQL (Chunk-Metadaten + Content)
    * Speicherung in Qdrant (Dense + Sparse als Named Vectors)

---

### Neue API

```http
DELETE /api/documents/{documentId}
```

**Delete-Reihenfolge:**
1. Qdrant (Dense + Sparse Vectors per documentId)
2. PostgreSQL (Chunks, dann Dokument)

---

### Neue Verantwortung

* Datenkonsistenz über PostgreSQL und Qdrant sicherstellen
* PostgreSQL ist Source of Truth für Metadaten und Chunk-Content

---

## 5.2 rag-service

### Änderungstyp: 🔄 Erweitert

---

### Bestehende Funktionalität

* Query → Embedding → Vector Search (Dense) → LLM

---

### Neue Anforderungen

#### 🔄 Geändert

* Vector Search wird ersetzt durch Hybrid Search (Dense + Sparse in Qdrant)

#### 🆕 Neu

* Sparse-Vektor-Abfrage (BM42) direkt gegen Qdrant
* Score Fusion via RRF (Reciprocal Rank Fusion) — server-seitig in Qdrant

---

### Neuer Ablauf

1. Query → Dense Embedding (Ollama)
2. Query → Sparse Embedding (BM42, Qdrant-intern)
3. Qdrant Hybrid Search (Dense + Sparse parallel, RRF server-seitig)
4. Top-K Ergebnisse
5. Kontext → LLM

**Hinweis:** Da Qdrant die RRF-Fusion server-seitig ausführt, entfällt manuelles Score-Merging im Service-Code.

---

## 5.3 shared-lib

### Änderungstyp: 🔄 Erweitert

---

### Änderungen

* `ChunkSearchResult` bleibt erhalten, wird bei Bedarf erweitert (kein Rename)
* `DocumentChunk` bleibt erhalten (documentId bereits vorhanden)
* Neue Interfaces:

    * `Chunker` — Abstraktion für Chunking-Strategie
    * `RetrievalService` — Abstraktion für Hybrid-Retrieval

---

## 5.4 llm-service

### Änderungstyp: ➖ Unverändert

---

## 6. Neue Komponenten

---

## 6.1 PostgreSQL

### Typ: 🆕 Neu

### ORM: Spring Data JPA

### Schema

#### Tabelle: `documents`

| Spalte           | Typ          | Beschreibung                           |
| ---------------- | ------------ | -------------------------------------- |
| `id`             | UUID (PK)    | Global eindeutige Dokument-ID          |
| `filename`       | VARCHAR      | Originaler Dateiname                   |
| `file_size`      | BIGINT       | Dateigröße in Bytes                    |
| `mime_type`      | VARCHAR      | MIME-Type (z. B. `application/pdf`)    |
| `chunk_count`    | INT          | Anzahl erzeugter Chunks                |
| `status`         | VARCHAR      | Ingestion-Status (z. B. `COMPLETED`)   |
| `upload_timestamp` | TIMESTAMP  | Zeitpunkt des Uploads                  |

#### Tabelle: `chunks`

| Spalte        | Typ       | Beschreibung                              |
| ------------- | --------- | ----------------------------------------- |
| `id`          | UUID (PK) | Global eindeutige Chunk-ID                |
| `document_id` | UUID (FK) | Referenz auf `documents.id`               |
| `chunk_index` | INT       | Position des Chunks im Dokument           |
| `content`     | TEXT      | Vollständiger Text des Chunks             |
| `created_at`  | TIMESTAMP | Zeitpunkt der Chunk-Erstellung            |

**Hinweis:** `content` wird persistiert, damit PostgreSQL als Source of Truth für Rebuild des Qdrant-Index dienen kann.

### Docker Compose

PostgreSQL wird als neuer Service in `docker-compose.yml` ergänzt (Port 5432, Standard).

---

## 6.2 Qdrant Sparse Vectors (BM42)

### Typ: 🔄 Erweiterung bestehender Qdrant-Instanz

### Named Vectors in Qdrant-Collection

| Name     | Typ    | Beschreibung                         |
| -------- | ------ | ------------------------------------ |
| `dense`  | Dense  | Embedding-Vektor (768-dim, Cosine)   |
| `sparse` | Sparse | BM42-Vektor für Keyword Search       |

**Hinweis:** Die bestehende Collection `ragnarok` muss mit Named Vectors neu erstellt werden (blank start, keine Migration notwendig).

### Hybrid Search

* Qdrant führt Dense Search + Sparse Search **parallel** aus
* Score Fusion via **Reciprocal Rank Fusion (RRF)** — server-seitig in Qdrant
* Kein manuelles Score-Merging im Java-Code notwendig

### Delete

* `deleteByDocumentId` löscht alle Qdrant-Punkte (Dense + Sparse) per Filter auf `documentId` im Payload

---

## 7. Smart Chunking

### Änderungstyp: 🔄 Ersetzt bestehendes Chunking

---

### Unterschied zum bisherigen System

| Alt                          | Neu                              |
| ---------------------------- | -------------------------------- |
| Fixe Zeichengröße (512)      | Struktur-basiert (Absatz/Satz)   |
| Overlap in Zeichen (50)      | Overlap in ganzen Sätzen         |
| Kontextverlust möglich       | Kontext-erhaltend                |
| `ChunkingUtil.chunkText()`   | Neues `Chunker`-Interface + Impl |

---

### Algorithmus: Rekursives Paragraph + Sentence Chunking

**Implementierung mit Java-Bordmitteln — keine neue Dependency.**

**Ablauf:**

1. Text an Absatzgrenzen splitten (`\n\n`)
2. Ist ein Absatz größer als `maxChunkSize` → weiter an Satzgrenzen splitten via `BreakIterator.getSentenceInstance(Locale.getDefault())`
3. Overlap: Die letzten N Sätze des vorherigen Chunks werden dem nächsten vorangestellt

**Konfigurierbare Parameter:**

| Parameter        | Beschreibung                              | Default (Vorschlag) |
| ---------------- | ----------------------------------------- | ------------------- |
| `maxChunkSize`   | Maximale Zeichenanzahl pro Chunk          | 1000                |
| `overlapSentences` | Anzahl überlappender Sätze zwischen Chunks | 1                |

---

## 8. Hybrid Search

### Änderungstyp: 🔄 Ersetzt Vector Search

---

### Unterschied

| Alt                    | Neu                                    |
| ---------------------- | -------------------------------------- |
| Nur Dense Embedding    | Dense (Embedding) + Sparse (BM42)      |
| Einfache Top-K         | RRF Score Fusion (server-seitig)       |
| Manueller Qdrant-Aufruf | Qdrant Hybrid Query API               |

---

### Score Fusion: Reciprocal Rank Fusion (RRF)

* RRF wird **server-seitig von Qdrant** ausgeführt
* Formel: `score(d) = Σ 1 / (k + rank(d))` mit `k = 60` (Qdrant-Standard)
* Kein eigener Fusion-Code im Java-Service notwendig

---

## 9. Delete-Funktion

### Typ: 🆕 Neu

---

### Anforderungen

Löscht Daten aus:

1. Qdrant (Dense + Sparse Vectors, Filter auf `documentId`)
2. PostgreSQL Tabelle `chunks` (WHERE document_id = ?)
3. PostgreSQL Tabelle `documents` (WHERE id = ?)

---

### Wichtig

* Keine verwaisten Daten in Qdrant oder PostgreSQL
* Reihenfolge zwingend einhalten:
    1. Qdrant (externe Systeme zuerst)
    2. PostgreSQL Chunks
    3. PostgreSQL Dokument

---

## 10. Konsistenzanforderungen

### IDs

* Alle IDs sind **UUID v4**, generiert im `document-ingestion-service`
* documentId und chunkId müssen in PostgreSQL und Qdrant identisch sein
* Qdrant-Payload enthält `documentId` und `chunkId` für Filter-Operationen

### Synchronität

* PostgreSQL ist Source of Truth für Metadaten und Chunk-Content
* Qdrant ist Search Index (ableitbar aus PostgreSQL)
* Bei Inkonsistenz: PostgreSQL gilt als autoritativ

---

## 11. Auswirkungen auf bestehende Implementierung

### Muss angepasst werden

* `document-ingestion-service`:
    * Ingestion-Pipeline um PostgreSQL-Persistenz erweitern
    * `ChunkingUtil` durch `Chunker`-Implementierung ersetzen
    * Qdrant-Client für Named Vectors (Dense + Sparse) erweitern
    * Delete-Endpoint ergänzen

* `ragnarok-service`:
    * `QdrantVectorSearchClient` auf Hybrid Search umstellen (Named Vectors + RRF)
    * Embedding-Aufruf bleibt erhalten

* `shared-lib`:
    * `Chunker`-Interface hinzufügen
    * `RetrievalService`-Interface hinzufügen
    * `ChunkSearchResult` bei Bedarf erweitern

---

### Kann übernommen werden

* LLM Integration (llm-service unverändert)
* API-Struktur (REST, Ports)
* Grundlegende Service-Struktur
* Apache Tika Parsing
* Ollama Embedding Client

---

## 12. Tests (Erweiterung)

### Neue Tests notwendig

* PostgreSQL Integration (Spring Data JPA Repositories)
* Delete-End-to-End (Qdrant + PostgreSQL)
* Hybrid Search Ranking (Dense + Sparse, RRF)
* Smart Chunking (Paragraph- und Satzgrenzen, Overlap)
* Konsistenzprüfung (IDs stimmen in PostgreSQL und Qdrant überein)

---

## 13. README.md Anpassungen

### Muss erweitert werden um:

* PostgreSQL (Setup, Schema, Spring Data JPA)
* Qdrant Sparse Vectors / BM42 (Named Vectors, Hybrid Search)
* Delete Flow
* Smart Chunking Algorithmus
* Neues Architekturdiagramm

---

## 14. Coding Guidelines

Alle Änderungen müssen:

* immutable sein
* `final` Variablen verwenden
* Lombok nutzen
* Clean Code einhalten

---

## 15. Definition of Done

Die Änderung ist abgeschlossen, wenn:

* PostgreSQL integriert ist (JPA, Schema, Docker Compose)
* Smart Chunking aktiv ist (BreakIterator, Paragraph + Sentence)
* Hybrid Search aktiv ist (Qdrant Dense + Sparse, RRF)
* Delete vollständig funktioniert (Qdrant + PostgreSQL, korrekte Reihenfolge)
* bestehende Funktionalität weiterhin funktioniert
* alle Tests erfolgreich sind
* README aktualisiert ist

---

## 16. Zusammenfassung

Diese Änderung transformiert das bestehende System von:

> einfachem Vector-RAG

zu:

> **robustem, nachvollziehbarem, erweiterbarem RAG-System mit Enterprise-Fähigkeiten**

### Entscheidungslog

| Thema | Entscheidung | Begründung |
| --- | --- | --- |
| Keyword Index Technologie | Qdrant Sparse Vectors (BM42) | Performance bei hoher Dokumentanzahl, kein separater Service, atomares Delete |
| Score Fusion | Reciprocal Rank Fusion (RRF) | Robuster Standard, server-seitig in Qdrant, kein Java-Code notwendig |
| Smart Chunking | Java `BreakIterator` (Paragraph + Satz) | Keine neue Dependency, passt zur Code-Philosophie |
| Chunk Content persistieren | Ja, in PostgreSQL | Rebuild-Fähigkeit des Qdrant-Index, Source of Truth |
| Keyword Search Kommunikation | ragnarok-service → Qdrant direkt | Kein Umweg über ingestion-service |
| ORM | Spring Data JPA | Konsistenz mit bestehendem Spring-Stack |
| Datenmigration | Keine (blank start) | Vereinfachte Einführung, kein Legacy-Daten-Handling |
| ChunkSearchResult | Beibehalten, bei Bedarf erweitern | Kein Breaking Change in bestehenden Consumers |
