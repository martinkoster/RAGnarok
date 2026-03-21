package de.ragnarok.ingestion.store;

import de.ragnarok.shared.dto.ChunkSearchResult;
import de.ragnarok.shared.dto.DocumentChunk;

import java.util.List;

public interface VectorStorePort {

    void store(DocumentChunk chunk, List<Float> denseEmbedding);

    List<ChunkSearchResult> findSimilar(List<Float> queryEmbedding, int topK);

    void deleteByDocumentId(String documentId);

    int count();
}
