package de.ragnarok.shared.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ChunkingUtil {

    public static final int DEFAULT_CHUNK_SIZE = 512;
    public static final int DEFAULT_OVERLAP = 50;

    private ChunkingUtil() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    public static List<String> chunkText(final String text, final int chunkSize, final int overlap) {
        if (text == null) {
            throw new IllegalArgumentException("Text must not be null");
        }
        if (text.isBlank()) {
            return Collections.emptyList();
        }
        final List<String> chunks = new ArrayList<>();
        final int step = chunkSize - overlap;
        for (int start = 0; start < text.length(); start += step) {
            final int end = Math.min(start + chunkSize, text.length());
            chunks.add(text.substring(start, end));
            if (end == text.length()) {
                break;
            }
        }
        return chunks;
    }

    public static List<String> chunkText(final String text) {
        return chunkText(text, DEFAULT_CHUNK_SIZE, DEFAULT_OVERLAP);
    }
}
