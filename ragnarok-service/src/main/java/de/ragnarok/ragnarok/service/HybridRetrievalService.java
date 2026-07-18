package de.ragnarok.ragnarok.service;

import de.ragnarok.ragnarok.client.VectorSearchClient;
import de.ragnarok.shared.dto.ChunkSearchResult;
import de.ragnarok.shared.retrieval.RetrievalService;

import java.util.List;

public class HybridRetrievalService implements RetrievalService {

    private final VectorSearchClient vectorSearchClient;

    public HybridRetrievalService(final VectorSearchClient vectorSearchClient) {
        this.vectorSearchClient = vectorSearchClient;
    }

    @Override
    public List<ChunkSearchResult> retrieve(final String query, final int topK) {
        return vectorSearchClient.searchSimilar(query, topK);
    }
}
