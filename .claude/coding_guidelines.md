## Coding Guidelines

### Grundprinzipien

* Der Code muss den Prinzipien von **Clean Code** folgen:

  * Lesbarkeit hat oberste Priorität
  * Kleine, fokussierte Klassen und Methoden
  * Eine Methode erfüllt genau eine Aufgabe (Single Responsibility Principle)
  * Aussagekräftige Namen statt Kommentare

---

### Immutability & Variablen

* Verwende **immutables** wo immer möglich
* Alle Variablen sind standardmäßig als `final` zu deklarieren
* Klassen sollten bevorzugt immutable sein:

  * Felder `private final`
  * Keine Setter
  * Zustand wird ausschließlich über den Konstruktor gesetzt

Beispiel:

```java
@Getter
public class DocumentChunk {

    private final String content;
    private final int index;

    public DocumentChunk(final String content, final int index) {
        this.content = content;
        this.index = index;
    }
}
```

---

### Lombok Verwendung

* Verwende **Lombok** zur Reduktion von Boilerplate-Code
* Getter und Setter sollen **nicht manuell geschrieben**, sondern durch Lombok generiert werden

#### Regeln:

* Für immutable Klassen:

  * Verwende `@Getter`
  * **Keine Setter generieren**
* Für mutable Klassen (nur wenn zwingend erforderlich):

  * Verwende `@Getter` und `@Setter`
* Für Konstruktoren:

  * Verwende `@RequiredArgsConstructor` für Klassen mit `final` Feldern

Beispiel immutable:

```java
@Getter
@RequiredArgsConstructor
public class QueryRequest {

    private final String question;
}
```

Beispiel mutable (nur wenn nötig):

```java
@Getter
@Setter
public class DocumentMetadata {

    private String title;
    private String author;
}
```

---

### Naming Conventions

* Klassen: `PascalCase` (z. B. `DocumentService`)
* Methoden & Variablen: `camelCase`
* Konstanten: `UPPER_SNAKE_CASE`
* Namen müssen semantisch eindeutig sein:

  * ❌ `data`, `temp`, `value`
  * ✅ `documentContent`, `chunkIndex`, `queryRequest`

---

### Methoden-Design

* Methoden sollen:

  * maximal ~20–30 Zeilen lang sein
  * nur eine logische Aufgabe erfüllen
* Frühzeitige Rückgaben (Guard Clauses) statt verschachtelter `if`-Strukturen

Beispiel:

```java
public String extractText(final File file) {
    if (file == null) {
        throw new IllegalArgumentException("file must not be null");
    }

    if (!file.exists()) {
        throw new IllegalArgumentException("file does not exist");
    }

    return doExtract(file);
}
```

---

### Fehlerbehandlung

* Verwende **spezifische Exceptions**, keine generischen `Exception`
* Keine stillen Fehler (`catch` ohne Handling ist verboten)
* Fehler müssen:

  * geloggt werden
  * oder bewusst weitergeworfen werden

---

### Logging

* Verwende SLF4J
* Keine `System.out.println`
* Log-Level sinnvoll einsetzen:

  * `INFO`: wichtige Systemereignisse
  * `DEBUG`: technische Details
  * `ERROR`: Fehlerfälle

---

### Architektur & Struktur

* Klare Trennung der Layer:

  * Controller (API)
  * Service (Business Logic)
  * Repository (Datenzugriff)
* Keine Business-Logik im Controller
* DTOs sind immutable

---

### Dependency Injection

* Nur **Constructor Injection**
* Keine Field Injection
* Abhängigkeiten immer `final`

Beispiel:

```java
@Service
@RequiredArgsConstructor
public class QueryService {

    private final LlmClient llmClient;
}
```

---

### Tests

* Frameworks:

  * JUnit 5
  * AssertJ (verpflichtend)

* Anforderungen:

  * Aussagekräftige Testnamen
  * AAA-Pattern (Arrange, Act, Assert)
  * Keine Logik in Tests

Beispiel:

```java
@Test
void shouldReturnChunksForValidDocument() {
    // Arrange
    final DocumentService service = new DocumentService();

    // Act
    final List<DocumentChunk> result = service.process("test");

    // Assert
    assertThat(result).isNotEmpty();
}
```

---

### Vermeide

* ❌ Mutable globale Zustände
* ❌ Lange Methoden (>50 Zeilen)
* ❌ Magische Zahlen (stattdessen Konstanten verwenden)
* ❌ Tief verschachtelte Logik
* ❌ Getter/Setter manuell schreiben

---

### Bevorzuge

* ✅ Lombok für Boilerplate-Reduktion
* ✅ Komposition über Vererbung
* ✅ Value Objects
* ✅ Kleine, testbare Einheiten
* ✅ Frühzeitige Validierung von Eingaben
* ✅ Explizite statt implizite Logik

---

### Optional (empfohlen)

* Verwende Java Records für einfache DTOs:

```java
public record QueryRequest(String question) {}
```

(Hinweis: Records sind per Definition immutable und benötigen kein Lombok)
