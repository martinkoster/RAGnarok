package de.ragnarok.ragnarok.client;

import de.ragnarok.ragnarok.exception.QueryException;
import de.ragnarok.shared.dto.ChunkSearchResult;
import de.ragnarok.shared.dto.DocumentChunk;
import io.qdrant.client.QdrantClient;
import io.qdrant.client.grpc.Points.ScoredPoint;
import io.qdrant.client.grpc.Points.SearchPoints;
import io.qdrant.client.grpc.Points.WithPayloadSelector;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;

import static io.qdrant.client.grpc.JsonWithInt.Value;

public class QdrantVectorSearchClient implements VectorSearchClient {

    private static final Logger log = LoggerFactory.getLogger(QdrantVectorSearchClient.class);

    private final QdrantClient qdrantClient;
    private final EmbeddingClient embeddingClient;
    private final String collectionName;

    public QdrantVectorSearchClient(final QdrantClient qdrantClient,
                                    final EmbeddingClient embeddingClient,
                                    final String collectionName) {
        this.qdrantClient = qdrantClient;
        this.embeddingClient = embeddingClient;
        this.collectionName = collectionName;
    }

    @Override
    public List<ChunkSearchResult> searchSimilar(final String query, final int topK) {
        log.info("Searching Qdrant collection '{}' for top {} results", collectionName, topK);
        try {
            final List<Float> queryEmbedding = embeddingClient.createEmbedding(query);

            final List<ScoredPoint> results = qdrantClient.searchAsync(
                    SearchPoints.newBuilder()
                            .setCollectionName(collectionName)
                            .addAllVector(queryEmbedding)
                            .setLimit(topK)
                            .setWithPayload(WithPayloadSelector.newBuilder().setEnable(true).build())
                            .build()
            ).get();

            log.info("Found {} results in Qdrant", results.size());
            return results.stream()
                    .map(this::toChunkSearchResult)
                    .toList();
        } catch (final Exception e) {
            log.error("Failed to search Qdrant collection '{}'", collectionName, e);
            throw new QueryException("Failed to search vector store: " + e.getMessage(), e);
        }
    }

    private ChunkSearchResult toChunkSearchResult(final ScoredPoint point) {
        final Map<String, Value> payload = point.getPayloadMap();
        final DocumentChunk chunk = new DocumentChunk(
                point.getId().getUuid(),
                payload.get("content").getStringValue(),
                (int) payload.get("chunkIndex").getIntegerValue(),
                payload.get("documentId").getStringValue(),
                payload.get("documentName").getStringValue()
        );
        return new ChunkSearchResult(chunk, point.getScore());
    }
}
