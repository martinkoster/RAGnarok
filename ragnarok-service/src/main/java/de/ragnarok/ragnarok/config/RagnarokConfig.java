package de.ragnarok.ragnarok.config;

import de.ragnarok.ragnarok.client.EmbeddingClient;
import de.ragnarok.ragnarok.client.LlmClient;
import de.ragnarok.ragnarok.client.OllamaEmbeddingClient;
import de.ragnarok.ragnarok.client.QdrantVectorSearchClient;
import de.ragnarok.ragnarok.client.RestLlmClient;
import de.ragnarok.ragnarok.client.VectorSearchClient;
import de.ragnarok.ragnarok.service.HybridRetrievalService;
import de.ragnarok.shared.retrieval.RetrievalService;
import io.qdrant.client.QdrantClient;
import io.qdrant.client.QdrantGrpcClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(RagnarokProperties.class)
public class RagnarokConfig {

    @Bean
    public QdrantClient qdrantClient(final RagnarokProperties props) {
        return new QdrantClient(
                QdrantGrpcClient.newBuilder(
                        props.getQdrant().getHost(),
                        props.getQdrant().getPort(),
                        false
                ).build()
        );
    }

    @Bean
    public EmbeddingClient ollamaEmbeddingClient(final RagnarokProperties props) {
        return new OllamaEmbeddingClient(
                props.getOllama().getUrl(),
                props.getOllama().getEmbeddingModel()
        );
    }

    @Bean
    public VectorSearchClient qdrantVectorSearchClient(final QdrantClient qdrantClient,
                                                       final EmbeddingClient embeddingClient,
                                                       final RagnarokProperties props) {
        return new QdrantVectorSearchClient(
                qdrantClient,
                embeddingClient,
                props.getQdrant().getCollectionName()
        );
    }

    @Bean
    public RetrievalService hybridRetrievalService(final VectorSearchClient vectorSearchClient) {
        return new HybridRetrievalService(vectorSearchClient);
    }

    @Bean
    public RestClient llmRestClient(final RagnarokProperties props) {
        return RestClient.builder()
                .baseUrl(props.getLlmServiceUrl())
                .build();
    }

    @Bean
    public LlmClient restLlmClient(final RestClient llmRestClient) {
        return new RestLlmClient(llmRestClient);
    }
}
