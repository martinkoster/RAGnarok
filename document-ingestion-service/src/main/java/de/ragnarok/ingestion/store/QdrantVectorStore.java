package de.ragnarok.ingestion.store;

import de.ragnarok.shared.dto.ChunkSearchResult;
import de.ragnarok.shared.dto.DocumentChunk;
import io.qdrant.client.QdrantClient;
import io.qdrant.client.grpc.Collections.Distance;
import io.qdrant.client.grpc.Collections.VectorParams;
import io.qdrant.client.grpc.Points.PointStruct;
import io.qdrant.client.grpc.Points.ScoredPoint;
import io.qdrant.client.grpc.Points.SearchPoints;
import io.qdrant.client.grpc.Points.WithPayloadSelector;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.UUID;

import static io.qdrant.client.PointIdFactory.id;
import static io.qdrant.client.ValueFactory.value;
import static io.qdrant.client.VectorsFactory.vectors;

public class QdrantVectorStore implements VectorStorePort {

    private static final Logger log = LoggerFactory.getLogger(QdrantVectorStore.class);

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
                client.createCollectionAsync(
                        collectionName,
                        VectorParams.newBuilder()
                                .setSize(vectorDimensions)
                                .setDistance(Distance.Cosine)
                                .build()
                ).get();
                log.info("Created Qdrant collection '{}' with {} dimensions", collectionName, vectorDimensions);
            } else {
                log.info("Qdrant collection '{}' already exists", collectionName);
            }
        } catch (final Exception e) {
            log.error("Failed to initialize Qdrant collection '{}': {}", collectionName, e.getMessage(), e);
            throw new IllegalStateException("Cannot initialize Qdrant collection", e);
        }
    }

    @Override
    public void store(final DocumentChunk chunk, final List<Float> embedding) {
        log.debug("Storing chunk {} in Qdrant collection '{}'", chunk.id(), collectionName);
        try {
            final PointStruct point = PointStruct.newBuilder()
                    .setId(id(UUID.fromString(chunk.id())))
                    .setVectors(vectors(embedding))
                    .putPayload("content", value(chunk.content()))
                    .putPayload("documentId", value(chunk.documentId()))
                    .putPayload("documentName", value(chunk.documentName()))
                    .putPayload("chunkIndex", value((long) chunk.index()))
                    .build();

            client.upsertAsync(collectionName, List.of(point)).get();
            log.debug("Stored chunk {} successfully", chunk.id());
        } catch (final Exception e) {
            throw new IllegalStateException("Failed to store chunk in Qdrant: " + chunk.id(), e);
        }
    }

    @Override
    public List<ChunkSearchResult> findSimilar(final List<Float> queryEmbedding, final int topK) {
        final int k = topK > 0 ? topK : defaultTopK;
        log.debug("Searching for top {} similar chunks in Qdrant collection '{}'", k, collectionName);
        try {
            final List<ScoredPoint> results = client.searchAsync(
                    SearchPoints.newBuilder()
                            .setCollectionName(collectionName)
                            .addAllVector(queryEmbedding)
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
    public int count() {
        try {
            final long count = client.getCollectionInfoAsync(collectionName).get().getVectorsCount();
            return (int) count;
        } catch (final Exception e) {
            log.warn("Failed to get count from Qdrant: {}", e.getMessage());
            return 0;
        }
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
