package de.ragnarok.shared.dto;

public record DocumentChunk(
        String id,
        String content,
        int index,
        String documentId,
        String documentName
) {}
