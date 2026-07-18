package de.ragnarok.shared.sparse;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SparseVectorComputerTest {

    @Test
    void shouldReturnEmptyEmbeddingForNullText() {
        // Act
        final SparseEmbedding result = SparseVectorComputer.compute(null);

        // Assert
        assertThat(result.indices()).isEmpty();
        assertThat(result.values()).isEmpty();
    }

    @Test
    void shouldReturnEmptyEmbeddingForBlankText() {
        // Act
        final SparseEmbedding result = SparseVectorComputer.compute("   ");

        // Assert
        assertThat(result.indices()).isEmpty();
        assertThat(result.values()).isEmpty();
    }

    @Test
    void shouldProduceNonEmptyEmbeddingForValidText() {
        // Act
        final SparseEmbedding result = SparseVectorComputer.compute("hello world");

        // Assert
        assertThat(result.indices()).isNotEmpty();
        assertThat(result.values()).isNotEmpty();
        assertThat(result.indices()).hasSameSizeAs(result.values());
    }

    @Test
    void shouldProduceNormalizedValues() {
        // Act
        final SparseEmbedding result = SparseVectorComputer.compute("hello world foo bar");

        // Assert
        final double norm = result.values().stream()
                .mapToDouble(v -> v * v)
                .sum();
        assertThat(norm).isCloseTo(1.0, org.assertj.core.data.Offset.offset(0.001));
    }

    @Test
    void shouldProduceIndicesWithinVocabularyBounds() {
        // Act
        final SparseEmbedding result = SparseVectorComputer.compute("test document with multiple tokens");

        // Assert
        assertThat(result.indices()).allMatch(index -> index >= 0 && index < 100_000);
    }

    @Test
    void shouldBeCaseInsensitive() {
        // Act
        final SparseEmbedding lower = SparseVectorComputer.compute("hello world");
        final SparseEmbedding upper = SparseVectorComputer.compute("HELLO WORLD");

        // Assert
        assertThat(lower.indices()).containsExactlyInAnyOrderElementsOf(upper.indices());
    }

    @Test
    void shouldCountTokenFrequenciesCorrectly() {
        // Arrange — "hello" appears twice, "world" once
        final String text = "hello world hello";

        // Act
        final SparseEmbedding result = SparseVectorComputer.compute(text);

        // Assert
        final int helloIndex = Math.abs("hello".hashCode()) % 100_000;
        final int worldIndex = Math.abs("world".hashCode()) % 100_000;

        final int helloPos = result.indices().indexOf(helloIndex);
        final int worldPos = result.indices().indexOf(worldIndex);

        assertThat(helloPos).isGreaterThanOrEqualTo(0);
        assertThat(worldPos).isGreaterThanOrEqualTo(0);
        assertThat(result.values().get(helloPos)).isGreaterThan(result.values().get(worldPos));
    }

    @Test
    void shouldProduceUniqueIndices() {
        // Act
        final SparseEmbedding result = SparseVectorComputer.compute("the quick brown fox jumps over the lazy dog");

        // Assert
        final List<Integer> indices = result.indices();
        final long distinctCount = indices.stream().distinct().count();
        assertThat(distinctCount).isEqualTo(indices.size());
    }
}
