package de.ragnarok.ragnarok.client;

import de.ragnarok.shared.dto.ChunkSearchResult;
import com.google.common.util.concurrent.Futures;
import io.qdrant.client.QdrantClient;
import io.qdrant.client.grpc.Points.QueryPoints;
import io.qdrant.client.grpc.Points.ScoredPoint;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QdrantVectorSearchClientTest {

    @Mock
    private QdrantClient qdrantClient;

    @Mock
    private EmbeddingClient embeddingClient;

    private QdrantVectorSearchClient searchClient;

    @BeforeEach
    void setUp() {
        searchClient = new QdrantVectorSearchClient(qdrantClient, embeddingClient, "ragnarok");
    }

    @Test
    void shouldBuildHybridQueryWithDenseAndSparsePrefetch() throws Exception {
        // Arrange
        final List<Float> mockEmbedding = buildMockEmbedding();
        when(embeddingClient.createEmbedding(any())).thenReturn(mockEmbedding);
        when(qdrantClient.queryAsync(any(QueryPoints.class)))
                .thenReturn(Futures.immediateFuture(List.of()));

        // Act
        final List<ChunkSearchResult> results = searchClient.searchSimilar("test query", 5);

        // Assert
        assertThat(results).isEmpty();
        final ArgumentCaptor<QueryPoints> captor = ArgumentCaptor.forClass(QueryPoints.class);
        verify(qdrantClient).queryAsync(captor.capture());

        final QueryPoints capturedQuery = captor.getValue();
        assertThat(capturedQuery.getCollectionName()).isEqualTo("ragnarok");
        assertThat(capturedQuery.getPrefetchCount()).isEqualTo(2);
        assertThat(capturedQuery.getPrefetch(0).getUsing()).isEqualTo("dense");
        assertThat(capturedQuery.getPrefetch(1).getUsing()).isEqualTo("sparse");
        assertThat(capturedQuery.getQuery().getFusion().name()).isEqualTo("RRF");
        assertThat(capturedQuery.getLimit()).isEqualTo(5);
    }

    @Test
    void shouldUsePrefetchLimitOfFourTimesTopK() throws Exception {
        // Arrange
        final int topK = 3;
        when(embeddingClient.createEmbedding(any())).thenReturn(buildMockEmbedding());
        when(qdrantClient.queryAsync(any(QueryPoints.class)))
                .thenReturn(Futures.immediateFuture(List.of()));

        // Act
        searchClient.searchSimilar("some query", topK);

        // Assert
        final ArgumentCaptor<QueryPoints> captor = ArgumentCaptor.forClass(QueryPoints.class);
        verify(qdrantClient).queryAsync(captor.capture());
        assertThat(captor.getValue().getPrefetch(0).getLimit()).isEqualTo(topK * 4L);
        assertThat(captor.getValue().getPrefetch(1).getLimit()).isEqualTo(topK * 4L);
    }

    private List<Float> buildMockEmbedding() {
        final List<Float> embedding = new ArrayList<>();
        for (int i = 0; i < 768; i++) {
            embedding.add(0.01f);
        }
        return embedding;
    }
}
