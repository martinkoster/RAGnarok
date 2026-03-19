package de.ragnarok.shared.dto;

import java.util.List;

public record QueryResponse(String answer, String question, List<DocumentChunk> relevantChunks) {}
