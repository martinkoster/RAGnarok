package de.ragnarok.ingestion.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "ingestion")
public class IngestionProperties {

    private int topK = 5;
    private Qdrant qdrant = new Qdrant();
    private Ollama ollama = new Ollama();
    private SmartChunking smartChunking = new SmartChunking();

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
        private String llmModel = "llama3.2";
        private int vectorDimensions = 768;
    }

    @Getter
    @Setter
    public static class SmartChunking {
        private int maxChunkSize = 1000;
        private int overlapSentences = 1;
    }
}
