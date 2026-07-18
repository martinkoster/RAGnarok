package de.ragnarok.shared.sparse;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class SparseVectorComputer {

    private static final int VOCABULARY_SIZE = 100_000;

    private SparseVectorComputer() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    public static SparseEmbedding compute(final String text) {
        if (text == null || text.isBlank()) {
            return new SparseEmbedding(Collections.emptyList(), Collections.emptyList());
        }

        final Map<Integer, Float> termFrequencies = computeTermFrequencies(text);
        final float norm = computeNorm(termFrequencies);

        final List<Integer> indices = new ArrayList<>(termFrequencies.keySet());
        final List<Float> values = buildNormalizedValues(indices, termFrequencies, norm);

        return new SparseEmbedding(indices, values);
    }

    private static Map<Integer, Float> computeTermFrequencies(final String text) {
        final String[] tokens = text.toLowerCase().split("[^a-z0-9]+");
        final Map<Integer, Float> termFrequencies = new HashMap<>();

        for (final String token : tokens) {
            if (token.isBlank()) {
                continue;
            }
            final int index = Math.abs(token.hashCode()) % VOCABULARY_SIZE;
            termFrequencies.merge(index, 1.0f, Float::sum);
        }

        return termFrequencies;
    }

    private static float computeNorm(final Map<Integer, Float> termFrequencies) {
        return (float) Math.sqrt(
                termFrequencies.values().stream()
                        .mapToDouble(value -> value * value)
                        .sum()
        );
    }

    private static List<Float> buildNormalizedValues(final List<Integer> indices,
                                                     final Map<Integer, Float> termFrequencies,
                                                     final float norm) {
        final List<Float> values = new ArrayList<>(indices.size());
        for (final int index : indices) {
            final float rawValue = termFrequencies.get(index);
            values.add(norm > 0 ? rawValue / norm : rawValue);
        }
        return values;
    }
}
