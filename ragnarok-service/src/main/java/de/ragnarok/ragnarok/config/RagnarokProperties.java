package de.ragnarok.ragnarok.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "ragnarok")
public class RagnarokProperties {

    private String llmServiceUrl = "http://localhost:8082";
    private int topK = 5;
    private Qdrant qdrant = new Qdrant();
    private Ollama ollama = new Ollama();

    @Getter
    @Setter
    public static class Qdrant {
        private String host = "localhost";
        private int port = 6334;
        private String collectionName = "ragnarok";
    }

    @Getter
    @Setter
    public static class Ollama {
        private String url = "http://localhost:11434";
        private String embeddingModel = "nomic-embed-text";
    }
}
