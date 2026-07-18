package de.ragnarok.shared.util;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ChunkingUtilTest {

    @Test
    void shouldSplitTextIntoChunks() {
        // Arrange
        final String text = "a".repeat(1000);
        final int chunkSize = 200;
        final int overlap = 0;

        // Act
        final List<String> chunks = ChunkingUtil.chunkText(text, chunkSize, overlap);

        // Assert
        assertThat(chunks).isNotEmpty();
        assertThat(chunks).hasSize(5);
        assertThat(chunks.get(0)).hasSize(200);
    }

    @Test
    void shouldThrowExceptionForNullText() {
        // Arrange
        // (nothing to arrange)

        // Act & Assert
        assertThatThrownBy(() -> ChunkingUtil.chunkText(null, 100, 10))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Text must not be null");
    }

    @Test
    void shouldReturnEmptyListForEmptyText() {
        // Arrange
        final String text = "   ";

        // Act
        final List<String> chunks = ChunkingUtil.chunkText(text, 100, 10);

        // Assert
        assertThat(chunks).isEmpty();
    }

    @Test
    void shouldChunkTextWithDefaults() {
        // Arrange
        final String text = "a".repeat(600);

        // Act
        final List<String> chunks = ChunkingUtil.chunkText(text);

        // Assert
        assertThat(chunks).isNotEmpty();
        assertThat(chunks.get(0)).hasSize(ChunkingUtil.DEFAULT_CHUNK_SIZE);
    }

    @Test
    void shouldCreateOverlappingChunks() {
        // Arrange
        final String text = "abcdefghijklmnopqrstuvwxyz"; // 26 chars
        final int chunkSize = 10;
        final int overlap = 5;

        // Act
        final List<String> chunks = ChunkingUtil.chunkText(text, chunkSize, overlap);

        // Assert
        assertThat(chunks).isNotEmpty();
        assertThat(chunks.get(0)).isEqualTo("abcdefghij");
        assertThat(chunks.get(1)).isEqualTo("fghijklmno");
        // Each chunk starts 5 chars after the previous (step = 10 - 5 = 5)
        assertThat(chunks.get(0).substring(overlap)).isEqualTo(chunks.get(1).substring(0, chunkSize - overlap));
    }
}
