package de.ragnarok.ingestion.store;

import de.ragnarok.shared.dto.ChunkSearchResult;
import de.ragnarok.shared.dto.DocumentChunk;
import de.ragnarok.shared.sparse.SparseEmbedding;
import de.ragnarok.shared.sparse.SparseVectorComputer;
import io.qdrant.client.QdrantClient;
import io.qdrant.client.grpc.Collections.CreateCollection;
import io.qdrant.client.grpc.Collections.Distance;
import io.qdrant.client.grpc.Collections.SparseVectorParams;
import io.qdrant.client.grpc.Collections.SparseVectorConfig;
import io.qdrant.client.grpc.Collections.VectorParams;
import io.qdrant.client.grpc.Collections.VectorParamsMap;
import io.qdrant.client.grpc.Collections.VectorsConfig;
import io.qdrant.client.grpc.Points.Condition;
import io.qdrant.client.grpc.Points.FieldCondition;
import io.qdrant.client.grpc.Points.Filter;
import io.qdrant.client.grpc.Points.Match;
import io.qdrant.client.grpc.Points.NamedVectors;
import io.qdrant.client.grpc.Points.PointStruct;
import io.qdrant.client.grpc.Points.ScoredPoint;
import io.qdrant.client.grpc.Points.SearchPoints;
import io.qdrant.client.grpc.Points.SparseIndices;
import io.qdrant.client.grpc.Points.Vector;
import io.qdrant.client.grpc.Points.Vectors;
import io.qdrant.client.grpc.Points.WithPayloadSelector;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.UUID;

import static io.qdrant.client.PointIdFactory.id;
import static io.qdrant.client.ValueFactory.value;

public class QdrantVectorStore implements VectorStorePort {

    private static final Logger log = LoggerFactory.getLogger(QdrantVectorStore.class);

    private static final String DENSE_VECTOR_NAME = "dense";
    private static final String SPARSE_VECTOR_NAME = "sparse";

    private final QdrantClient client;
    private final String collectionName;
    private final int vectorDimensions;
    private final int defaultTopK;

    public QdrantVectorStore(final QdrantClient client, final String collectionName,
                             final int vectorDimensions, final int defaultTopK) {
        this.client = client;
        this.collectionName = collectionName;
        this.vectorDimensions = vectorDimensions;
        this.defaultTopK = defaultTopK;
    }

    @PostConstruct
    public void init() {
        try {
            final List<String> collections = client.listCollectionsAsync().get();
            if (!collections.contains(collectionName)) {
                createCollectionWithNamedVectors();
                log.info("Created Qdrant collection '{}' with dense ({} dims) and sparse named vectors",
                        collectionName, vectorDimensions);
            } else {
                log.info("Qdrant collection '{}' already exists", collectionName);
            }
        } catch (final Exception e) {
            log.error("Failed to initialize Qdrant collection '{}': {}", collectionName, e.getMessage(), e);
            throw new IllegalStateException("Cannot initialize Qdrant collection", e);
        }
    }

    @Override
    public void store(final DocumentChunk chunk, final List<Float> denseEmbedding) {
        log.debug("Storing chunk {} of document {} in Qdrant", chunk.id(), chunk.documentId());
        try {
            final SparseEmbedding sparseEmbedding = SparseVectorComputer.compute(chunk.content());
            final PointStruct point = buildPoint(chunk, denseEmbedding, sparseEmbedding);
            client.upsertAsync(collectionName, List.of(point)).get();
            log.debug("Stored chunk {} successfully", chunk.id());
        } catch (final Exception e) {
            throw new IllegalStateException("Failed to store chunk in Qdrant: " + chunk.id(), e);
        }
    }

    @Override
    public List<ChunkSearchResult> findSimilar(final List<Float> queryEmbedding, final int topK) {
        final int k = topK > 0 ? topK : defaultTopK;
        log.debug("Searching for top {} similar chunks via dense vector in collection '{}'", k, collectionName);
        try {
            final List<ScoredPoint> results = client.searchAsync(
                    SearchPoints.newBuilder()
                            .setCollectionName(collectionName)
                            .addAllVector(queryEmbedding)
                            .setVectorName(DENSE_VECTOR_NAME)
                            .setLimit(k)
                            .setWithPayload(WithPayloadSelector.newBuilder().setEnable(true).build())
                            .build()
            ).get();

            return results.stream()
                    .map(this::toChunkSearchResult)
                    .toList();
        } catch (final Exception e) {
            throw new IllegalStateException("Failed to search Qdrant collection: " + collectionName, e);
        }
    }

    @Override
    public void deleteByDocumentId(final String documentId) {
        log.info("Deleting all vectors for documentId '{}' from Qdrant collection '{}'", documentId, collectionName);
        try {
            client.deleteAsync(
                    collectionName,
                    Filter.newBuilder()
                            .addMust(Condition.newBuilder()
                                    .setField(FieldCondition.newBuilder()
                                            .setKey("documentId")
                                            .setMatch(Match.newBuilder()
                                                    .setKeyword(documentId)
                                                    .build())
                                            .build())
                                    .build())
                            .build()
            ).get();
            log.info("Deleted vectors for documentId '{}' from Qdrant", documentId);
        } catch (final Exception e) {
            throw new IllegalStateException("Failed to delete vectors for documentId: " + documentId, e);
        }
    }

    @Override
    public int count() {
        try {
            final long count = client.getCollectionInfoAsync(collectionName).get().getVectorsCount();
            return (int) count;
        } catch (final Exception e) {
            log.warn("Failed to get count from Qdrant: {}", e.getMessage());
            return 0;
        }
    }

    private void createCollectionWithNamedVectors() throws Exception {
        client.createCollectionAsync(
                CreateCollection.newBuilder()
                        .setCollectionName(collectionName)
                        .setVectorsConfig(VectorsConfig.newBuilder()
                                .setParamsMap(VectorParamsMap.newBuilder()
                                        .putMap(DENSE_VECTOR_NAME, VectorParams.newBuilder()
                                                .setSize(vectorDimensions)
                                                .setDistance(Distance.Cosine)
                                                .build())
                                        .build())
                                .build())
                        .setSparseVectorsConfig(SparseVectorConfig.newBuilder()
                                .putMap(SPARSE_VECTOR_NAME, SparseVectorParams.newBuilder().build())
                                .build())
                        .build()
        ).get();
    }

    private PointStruct buildPoint(final DocumentChunk chunk,
                                   final List<Float> denseEmbedding,
                                   final SparseEmbedding sparseEmbedding) {
        final Vector denseVector = Vector.newBuilder()
                .addAllData(denseEmbedding)
                .build();

        final Vector sparseVector = Vector.newBuilder()
                .setIndices(SparseIndices.newBuilder()
                        .addAllData(sparseEmbedding.indices())
                        .build())
                .addAllData(sparseEmbedding.values())
                .build();

        return PointStruct.newBuilder()
                .setId(id(UUID.fromString(chunk.id())))
                .setVectors(Vectors.newBuilder()
                        .setVectors(NamedVectors.newBuilder()
                                .putVectors(DENSE_VECTOR_NAME, denseVector)
                                .putVectors(SPARSE_VECTOR_NAME, sparseVector)
                                .build())
                        .build())
                .putPayload("content", value(chunk.content()))
                .putPayload("documentId", value(chunk.documentId()))
                .putPayload("documentName", value(chunk.documentName()))
                .putPayload("chunkIndex", value((long) chunk.index()))
                .build();
    }

    private ChunkSearchResult toChunkSearchResult(final ScoredPoint point) {
        final var payload = point.getPayloadMap();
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
