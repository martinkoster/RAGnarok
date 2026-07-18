package de.ragnarok.ingestion.config;

import de.ragnarok.ingestion.client.EmbeddingClient;
import de.ragnarok.ingestion.client.LlmClient;
import de.ragnarok.ingestion.client.OllamaEmbeddingClient;
import de.ragnarok.ingestion.client.OllamaLlmClient;
import de.ragnarok.ingestion.store.QdrantVectorStore;
import de.ragnarok.ingestion.store.VectorStorePort;
import io.qdrant.client.QdrantClient;
import io.qdrant.client.QdrantGrpcClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(IngestionProperties.class)
public class IngestionConfig {

    @Bean
    public QdrantClient qdrantClient(final IngestionProperties props) {
        return new QdrantClient(
                QdrantGrpcClient.newBuilder(
                        props.getQdrant().getHost(),
                        props.getQdrant().getPort(),
                        false
                ).build()
        );
    }

    @Bean
    public EmbeddingClient ollamaEmbeddingClient(final IngestionProperties props) {
        return new OllamaEmbeddingClient(
                props.getOllama().getUrl(),
                props.getOllama().getEmbeddingModel()
        );
    }

    @Bean
    public LlmClient ollamaLlmClient(final IngestionProperties props) {
        return new OllamaLlmClient(
                props.getOllama().getUrl(),
                props.getOllama().getLlmModel()
        );
    }

    @Bean
    public VectorStorePort qdrantVectorStore(final QdrantClient qdrantClient,
                                             final IngestionProperties props) {
        return new QdrantVectorStore(
                qdrantClient,
                props.getQdrant().getCollectionName(),
                props.getOllama().getVectorDimensions(),
                props.getTopK()
        );
    }
}
