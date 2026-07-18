package de.ragnarok.ingestion.chunker;

import de.ragnarok.ingestion.config.IngestionProperties;
import de.ragnarok.shared.dto.DocumentChunk;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SmartChunkerTest {

    private static final String DOCUMENT_ID = "doc-123";
    private static final String DOCUMENT_NAME = "test.txt";

    private SmartChunker smartChunker;

    @BeforeEach
    void setUp() {
        final IngestionProperties props = new IngestionProperties();
        props.getSmartChunking().setMaxChunkSize(200);
        props.getSmartChunking().setOverlapSentences(1);
        smartChunker = new SmartChunker(props);
    }

    @Test
    void shouldReturnEmptyListForBlankText() {
        // Act
        final List<DocumentChunk> chunks = smartChunker.chunk("   ", DOCUMENT_ID, DOCUMENT_NAME);

        // Assert
        assertThat(chunks).isEmpty();
    }

    @Test
    void shouldReturnEmptyListForNullText() {
        // Act
        final List<DocumentChunk> chunks = smartChunker.chunk(null, DOCUMENT_ID, DOCUMENT_NAME);

        // Assert
        assertThat(chunks).isEmpty();
    }

    @Test
    void shouldCreateSingleChunkForShortText() {
        // Arrange
        final String text = "This is a short sentence.";

        // Act
        final List<DocumentChunk> chunks = smartChunker.chunk(text, DOCUMENT_ID, DOCUMENT_NAME);

        // Assert
        assertThat(chunks).hasSize(1);
        assertThat(chunks.get(0).content()).isEqualTo("This is a short sentence.");
        assertThat(chunks.get(0).documentId()).isEqualTo(DOCUMENT_ID);
        assertThat(chunks.get(0).documentName()).isEqualTo(DOCUMENT_NAME);
        assertThat(chunks.get(0).index()).isZero();
    }

    @Test
    void shouldSplitTextAtParagraphBoundaries() {
        // Arrange — two clear paragraphs, each short enough for one chunk
        final String text = "First paragraph sentence one. First paragraph sentence two.\n\nSecond paragraph sentence.";

        // Act
        final List<DocumentChunk> chunks = smartChunker.chunk(text, DOCUMENT_ID, DOCUMENT_NAME);

        // Assert
        assertThat(chunks).isNotEmpty();
        final String combinedContent = chunks.stream()
                .map(DocumentChunk::content)
                .reduce("", (a, b) -> a + " " + b)
                .strip();
        assertThat(combinedContent).contains("First paragraph");
        assertThat(combinedContent).contains("Second paragraph");
    }

    @Test
    void shouldSplitLongParagraphBySentences() {
        // Arrange — one long paragraph that exceeds maxChunkSize
        final String sentence = "This is a sentence that is moderately long. ";
        final String text = sentence.repeat(10);

        // Act
        final List<DocumentChunk> chunks = smartChunker.chunk(text, DOCUMENT_ID, DOCUMENT_NAME);

        // Assert
        assertThat(chunks).hasSizeGreaterThan(1);
        for (final DocumentChunk chunk : chunks) {
            assertThat(chunk.content().length()).isLessThanOrEqualTo(
                    200 + sentence.length() // allow one extra sentence overflow for single-sentence chunks
            );
        }
    }

    @Test
    void shouldApplyOverlapBetweenChunks() {
        // Arrange — enough sentences to produce multiple chunks
        final StringBuilder text = new StringBuilder();
        for (int i = 1; i <= 20; i++) {
            text.append("Sentence number ").append(i).append(". ");
        }

        final IngestionProperties props = new IngestionProperties();
        props.getSmartChunking().setMaxChunkSize(80);
        props.getSmartChunking().setOverlapSentences(1);
        final SmartChunker chunkerWithOverlap = new SmartChunker(props);

        // Act
        final List<DocumentChunk> chunks = chunkerWithOverlap.chunk(text.toString(), DOCUMENT_ID, DOCUMENT_NAME);

        // Assert — with overlap, adjacent chunks should share at least one sentence
        assertThat(chunks).hasSizeGreaterThan(1);
        for (int i = 1; i < chunks.size(); i++) {
            final String previousContent = chunks.get(i - 1).content();
            final String currentContent = chunks.get(i).content();
            // The last sentence of the previous chunk should appear in the beginning of the current chunk
            final String lastSentenceOfPrevious = extractLastSentence(previousContent);
            assertThat(currentContent).startsWith(lastSentenceOfPrevious);
        }
    }

    @Test
    void shouldAssignSequentialIndices() {
        // Arrange
        final StringBuilder text = new StringBuilder();
        for (int i = 1; i <= 20; i++) {
            text.append("Sentence ").append(i).append(". ");
        }

        final IngestionProperties props = new IngestionProperties();
        props.getSmartChunking().setMaxChunkSize(60);
        props.getSmartChunking().setOverlapSentences(0);
        final SmartChunker chunkerNoOverlap = new SmartChunker(props);

        // Act
        final List<DocumentChunk> chunks = chunkerNoOverlap.chunk(text.toString(), DOCUMENT_ID, DOCUMENT_NAME);

        // Assert
        for (int i = 0; i < chunks.size(); i++) {
            assertThat(chunks.get(i).index()).isEqualTo(i);
        }
    }

    @Test
    void shouldGenerateUniqueIdsForAllChunks() {
        // Arrange
        final StringBuilder text = new StringBuilder();
        for (int i = 1; i <= 20; i++) {
            text.append("Sentence ").append(i).append(". ");
        }

        final IngestionProperties props = new IngestionProperties();
        props.getSmartChunking().setMaxChunkSize(60);
        props.getSmartChunking().setOverlapSentences(0);
        final SmartChunker chunkerNoOverlap = new SmartChunker(props);

        // Act
        final List<DocumentChunk> chunks = chunkerNoOverlap.chunk(text.toString(), DOCUMENT_ID, DOCUMENT_NAME);

        // Assert
        final long uniqueIds = chunks.stream().map(DocumentChunk::id).distinct().count();
        assertThat(uniqueIds).isEqualTo(chunks.size());
    }

    private String extractLastSentence(final String content) {
        final String[] parts = content.split("\\. ");
        return parts[parts.length - 1].strip();
    }
}
