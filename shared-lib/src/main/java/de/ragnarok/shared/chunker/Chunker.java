package de.ragnarok.shared.chunker;

import de.ragnarok.shared.dto.DocumentChunk;

import java.util.List;

public interface Chunker {

    List<DocumentChunk> chunk(String text, String documentId, String documentName);
}
