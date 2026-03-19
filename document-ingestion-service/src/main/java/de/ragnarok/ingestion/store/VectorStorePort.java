package de.ragnarok.ingestion.store;

import de.ragnarok.shared.dto.ChunkSearchResult;
import de.ragnarok.shared.dto.DocumentChunk;

import java.util.List;

public interface VectorStorePort {

    void store(DocumentChunk chunk, List<Float> embedding);

    List<ChunkSearchResult> findSimilar(List<Float> queryEmbedding, int topK);

    int count();
}
