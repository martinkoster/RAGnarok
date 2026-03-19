package de.ragnarok.ingestion.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.RestClient;

import java.util.List;

public class OllamaEmbeddingClient implements EmbeddingClient {

    private static final Logger log = LoggerFactory.getLogger(OllamaEmbeddingClient.class);

    private final RestClient restClient;
    private final String model;

    public OllamaEmbeddingClient(final String ollamaUrl, final String model) {
        this.restClient = RestClient.create(ollamaUrl);
        this.model = model;
    }

    private record EmbeddingRequest(String model, String prompt) {}
    private record EmbeddingResponse(List<Float> embedding) {}

    @Override
    public List<Float> createEmbedding(final String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Text must not be null or blank");
        }
        log.debug("Creating Ollama embedding for text of length {} using model {}", text.length(), model);

        final EmbeddingResponse response = restClient.post()
                .uri("/api/embeddings")
                .body(new EmbeddingRequest(model, text))
                .retrieve()
                .body(EmbeddingResponse.class);

        if (response == null || response.embedding() == null) {
            throw new IllegalStateException("Ollama returned null embedding for model: " + model);
        }

        log.debug("Received embedding of dimension {}", response.embedding().size());
        return response.embedding();
    }
}
