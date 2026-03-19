package de.ragnarok.ragnarok.client;

import java.util.List;

public interface EmbeddingClient {

    List<Float> createEmbedding(String text);
}
