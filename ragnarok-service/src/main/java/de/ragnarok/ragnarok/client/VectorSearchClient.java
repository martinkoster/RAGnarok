package de.ragnarok.ragnarok.client;

import de.ragnarok.shared.dto.ChunkSearchResult;

import java.util.List;

public interface VectorSearchClient {

    List<ChunkSearchResult> searchSimilar(String query, int topK);
}
