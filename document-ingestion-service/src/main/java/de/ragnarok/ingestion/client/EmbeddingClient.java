package de.ragnarok.ingestion.client;

import java.util.List;

public interface EmbeddingClient {

    List<Float> createEmbedding(String text);
}
