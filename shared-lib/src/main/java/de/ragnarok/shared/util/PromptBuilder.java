package de.ragnarok.shared.util;

import java.util.List;

public final class PromptBuilder {

    private PromptBuilder() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    public static String buildRagPrompt(final String question, final List<String> contextChunks) {
        if (question == null) {
            throw new IllegalArgumentException("Question must not be null");
        }
        if (contextChunks == null || contextChunks.isEmpty()) {
            return "Question: " + question + "\n\nAnswer:";
        }
        final String context = String.join("\n---\n", contextChunks);
        return "Context:\n" + context + "\n\nQuestion: " + question + "\n\nAnswer:";
    }
}
