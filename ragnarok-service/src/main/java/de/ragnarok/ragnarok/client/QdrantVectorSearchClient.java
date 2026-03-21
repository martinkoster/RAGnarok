package de.ragnarok.ragnarok.client;

import de.ragnarok.ragnarok.exception.QueryException;
import de.ragnarok.shared.dto.ChunkSearchResult;
import de.ragnarok.shared.dto.DocumentChunk;
import de.ragnarok.shared.sparse.SparseEmbedding;
import de.ragnarok.shared.sparse.SparseVectorComputer;
import io.qdrant.client.QdrantClient;
import io.qdrant.client.grpc.Points.DenseVector;
import io.qdrant.client.grpc.Points.Fusion;
import io.qdrant.client.grpc.Points.NamedVectors;
import io.qdrant.client.grpc.Points.PrefetchQuery;
import io.qdrant.client.grpc.Points.Query;
import io.qdrant.client.grpc.Points.QueryPoints;
import io.qdrant.client.grpc.Points.ScoredPoint;
import io.qdrant.client.grpc.Points.SparseIndices;
import io.qdrant.client.grpc.Points.Vector;
import io.qdrant.client.grpc.Points.VectorInput;
import io.qdrant.client.grpc.Points.WithPayloadSelector;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;

import static io.qdrant.client.grpc.JsonWithInt.Value;
import static io.qdrant.client.grpc.Points.SparseVector;

public class QdrantVectorSearchClient implements VectorSearchClient {

    private static final Logger log = LoggerFactory.getLogger(QdrantVectorSearchClient.class);

    private static final String DENSE_VECTOR_NAME = "dense";
    private static final String SPARSE_VECTOR_NAME = "sparse";
    private static final int PREFETCH_MULTIPLIER = 4;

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
        log.info("Hybrid search in Qdrant collection '{}' for top {} results", collectionName, topK);
        try {
            final List<Float> denseEmbedding = embeddingClient.createEmbedding(query);
            final SparseEmbedding sparseEmbedding = SparseVectorComputer.compute(query);
            final int prefetchLimit = topK * PREFETCH_MULTIPLIER;

            final QueryPoints queryPoints = QueryPoints.newBuilder()
                    .setCollectionName(collectionName)
                    .addPrefetch(buildDensePrefetch(denseEmbedding, prefetchLimit))
                    .addPrefetch(buildSparsePrefetch(sparseEmbedding, prefetchLimit))
                    .setQuery(Query.newBuilder().setFusion(Fusion.RRF).build())
                    .setLimit(topK)
                    .setWithPayload(WithPayloadSelector.newBuilder().setEnable(true).build())
                    .build();

            final List<ScoredPoint> results = qdrantClient.queryAsync(queryPoints).get();
            log.info("Hybrid search returned {} results", results.size());
            return results.stream().map(this::toChunkSearchResult).toList();
        } catch (final Exception e) {
            log.error("Hybrid search failed in Qdrant collection '{}'", collectionName, e);
            throw new QueryException("Failed to execute hybrid search: " + e.getMessage(), e);
        }
    }

    private PrefetchQuery buildDensePrefetch(final List<Float> denseEmbedding, final int limit) {
        final DenseVector denseVector = DenseVector.newBuilder()
                .addAllData(denseEmbedding)
                .build();

        return PrefetchQuery.newBuilder()
                .setQuery(Query.newBuilder()
                        .setNearest(VectorInput.newBuilder()
                                .setDense(denseVector)
                                .build())
                        .build())
                .setUsing(DENSE_VECTOR_NAME)
                .setLimit(limit)
                .build();
    }

    private PrefetchQuery buildSparsePrefetch(final SparseEmbedding sparseEmbedding, final int limit) {
        final SparseVector sparseVector = SparseVector.newBuilder()
                .addAllValues(sparseEmbedding.values())
                .addAllIndices(sparseEmbedding.indices())
                .build();

        return PrefetchQuery.newBuilder()
                .setQuery(Query.newBuilder()
                        .setNearest(VectorInput.newBuilder()
                                .setSparse(sparseVector)
                                .build())
                        .build())
                .setUsing(SPARSE_VECTOR_NAME)
                .setLimit(limit)
                .build();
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
