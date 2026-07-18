package de.ragnarok.ingestion.store;

import com.google.common.util.concurrent.Futures;
import de.ragnarok.shared.dto.ChunkSearchResult;
import de.ragnarok.shared.dto.DocumentChunk;
import io.qdrant.client.QdrantClient;
import io.qdrant.client.grpc.Collections.CollectionInfo;
import io.qdrant.client.grpc.Collections.CollectionOperationResponse;
import io.qdrant.client.grpc.Points.Filter;
import io.qdrant.client.grpc.Points.PointId;
import io.qdrant.client.grpc.Points.ScoredPoint;
import io.qdrant.client.grpc.Points.UpdateResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static io.qdrant.client.grpc.JsonWithInt.Value;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QdrantVectorStoreTest {

    private static final String COLLECTION = "ragnarok-test";
    private static final int DIMENSIONS = 4;
    private static final int DEFAULT_TOP_K = 5;

    @Mock
    private QdrantClient qdrantClient;

    private QdrantVectorStore vectorStore;

    @BeforeEach
    void setUp() {
        when(qdrantClient.listCollectionsAsync())
                .thenReturn(Futures.immediateFuture(List.of(COLLECTION)));

        vectorStore = new QdrantVectorStore(qdrantClient, COLLECTION, DIMENSIONS, DEFAULT_TOP_K);
        vectorStore.init();
    }

    @Test
    void shouldSkipCollectionCreationWhenAlreadyExists() {
        verify(qdrantClient).listCollectionsAsync();
    }

    @Test
    void shouldCreateCollectionWhenNotExists() {
        // Arrange
        when(qdrantClient.listCollectionsAsync())
                .thenReturn(Futures.immediateFuture(List.of()));
        when(qdrantClient.createCollectionAsync(any()))
                .thenReturn(Futures.immediateFuture(
                        CollectionOperationResponse.newBuilder().setResult(true).build()));

        final QdrantVectorStore freshStore = new QdrantVectorStore(qdrantClient, COLLECTION, DIMENSIONS, DEFAULT_TOP_K);

        // Act
        freshStore.init();

        // Assert
        verify(qdrantClient).createCollectionAsync(any());
    }

    @Test
    void shouldThrowWhenInitFails() {
        // Arrange
        when(qdrantClient.listCollectionsAsync())
                .thenReturn(Futures.immediateFailedFuture(new RuntimeException("connection refused")));

        final QdrantVectorStore failingStore = new QdrantVectorStore(qdrantClient, COLLECTION, DIMENSIONS, DEFAULT_TOP_K);

        // Act & Assert
        assertThatThrownBy(failingStore::init)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Cannot initialize Qdrant collection");
    }

    @Test
    void shouldStoreChunkWithDenseAndSparseVectors() {
        // Arrange
        final DocumentChunk chunk = new DocumentChunk(
                "550e8400-e29b-41d4-a716-446655440000", "some content", 0, "doc-1", "test.pdf");
        final List<Float> denseEmbedding = List.of(0.1f, 0.2f, 0.3f, 0.4f);
        when(qdrantClient.upsertAsync(eq(COLLECTION), any()))
                .thenReturn(Futures.immediateFuture(UpdateResult.newBuilder().build()));

        // Act
        vectorStore.store(chunk, denseEmbedding);

        // Assert
        verify(qdrantClient).upsertAsync(eq(COLLECTION), any());
    }

    @Test
    void shouldThrowWhenStoreFails() {
        // Arrange
        final DocumentChunk chunk = new DocumentChunk(
                "550e8400-e29b-41d4-a716-446655440000", "content", 0, "doc-1", "test.pdf");
        when(qdrantClient.upsertAsync(anyString(), any()))
                .thenReturn(Futures.immediateFailedFuture(new RuntimeException("write error")));

        // Act & Assert
        assertThatThrownBy(() -> vectorStore.store(chunk, List.of(0.1f, 0.2f, 0.3f, 0.4f)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Failed to store chunk");
    }

    @Test
    void shouldReturnMappedResultsFromFindSimilar() {
        // Arrange
        final ScoredPoint point = buildScoredPoint(
                "550e8400-e29b-41d4-a716-446655440000", "chunk content", 1, "doc-1", "doc.pdf", 0.95f);
        when(qdrantClient.searchAsync(any()))
                .thenReturn(Futures.immediateFuture(List.of(point)));

        // Act
        final List<ChunkSearchResult> results = vectorStore.findSimilar(List.of(0.1f, 0.2f, 0.3f, 0.4f), 5);

        // Assert
        assertThat(results).hasSize(1);
        assertThat(results.get(0).chunk().content()).isEqualTo("chunk content");
        assertThat(results.get(0).chunk().documentId()).isEqualTo("doc-1");
        assertThat(results.get(0).similarity()).isEqualTo(0.95f);
    }

    @Test
    void shouldUseDefaultTopKWhenZeroPassed() {
        // Arrange
        when(qdrantClient.searchAsync(any()))
                .thenReturn(Futures.immediateFuture(List.of()));

        // Act
        final List<ChunkSearchResult> results = vectorStore.findSimilar(List.of(0.1f, 0.2f, 0.3f, 0.4f), 0);

        // Assert
        assertThat(results).isEmpty();
        verify(qdrantClient).searchAsync(any());
    }

    @Test
    void shouldThrowWhenFindSimilarFails() {
        // Arrange
        when(qdrantClient.searchAsync(any()))
                .thenReturn(Futures.immediateFailedFuture(new RuntimeException("search error")));

        // Act & Assert
        assertThatThrownBy(() -> vectorStore.findSimilar(List.of(0.1f, 0.2f, 0.3f, 0.4f), 5))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Failed to search Qdrant collection");
    }

    @Test
    void shouldDeleteByDocumentId() {
        // Arrange
        when(qdrantClient.deleteAsync(eq(COLLECTION), any(Filter.class)))
                .thenReturn(Futures.immediateFuture(UpdateResult.newBuilder().build()));

        // Act
        vectorStore.deleteByDocumentId("doc-1");

        // Assert
        verify(qdrantClient).deleteAsync(eq(COLLECTION), any(Filter.class));
    }

    @Test
    void shouldThrowWhenDeleteFails() {
        // Arrange
        when(qdrantClient.deleteAsync(anyString(), any(Filter.class)))
                .thenReturn(Futures.immediateFailedFuture(new RuntimeException("delete error")));

        // Act & Assert
        assertThatThrownBy(() -> vectorStore.deleteByDocumentId("doc-1"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Failed to delete vectors");
    }

    @Test
    void shouldReturnCountFromQdrant() {
        // Arrange
        final CollectionInfo info = CollectionInfo.newBuilder().setVectorsCount(42L).build();
        when(qdrantClient.getCollectionInfoAsync(COLLECTION))
                .thenReturn(Futures.immediateFuture(info));

        // Act
        final int count = vectorStore.count();

        // Assert
        assertThat(count).isEqualTo(42);
    }

    @Test
    void shouldReturnZeroWhenCountFails() {
        // Arrange
        when(qdrantClient.getCollectionInfoAsync(anyString()))
                .thenReturn(Futures.immediateFailedFuture(new RuntimeException("unavailable")));

        // Act
        final int count = vectorStore.count();

        // Assert
        assertThat(count).isZero();
    }

    private ScoredPoint buildScoredPoint(final String uuid, final String content, final int chunkIndex,
                                          final String documentId, final String documentName, final float score) {
        return ScoredPoint.newBuilder()
                .setId(PointId.newBuilder().setUuid(uuid).build())
                .setScore(score)
                .putPayload("content", Value.newBuilder().setStringValue(content).build())
                .putPayload("chunkIndex", Value.newBuilder().setIntegerValue(chunkIndex).build())
                .putPayload("documentId", Value.newBuilder().setStringValue(documentId).build())
                .putPayload("documentName", Value.newBuilder().setStringValue(documentName).build())
                .build();
    }
}
