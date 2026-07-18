package de.ragnarok.shared.sparse;

import java.util.List;

public record SparseEmbedding(List<Integer> indices, List<Float> values) {
}
