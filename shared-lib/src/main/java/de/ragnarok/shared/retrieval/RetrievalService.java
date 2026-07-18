package de.ragnarok.shared.retrieval;

import de.ragnarok.shared.dto.ChunkSearchResult;

import java.util.List;

public interface RetrievalService {

    List<ChunkSearchResult> retrieve(String query, int topK);
}
