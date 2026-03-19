package de.ragnarok.ragnarok.service;

import de.ragnarok.ragnarok.client.LlmClient;
import de.ragnarok.ragnarok.client.VectorSearchClient;
import de.ragnarok.ragnarok.config.RagnarokProperties;
import de.ragnarok.ragnarok.exception.QueryException;
import de.ragnarok.shared.dto.ChunkSearchResult;
import de.ragnarok.shared.dto.DocumentChunk;
import de.ragnarok.shared.dto.GenerationResponse;
import de.ragnarok.shared.dto.QueryRequest;
import de.ragnarok.shared.dto.QueryResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QueryServiceTest {

    @Mock
    private VectorSearchClient vectorSearchClient;

    @Mock
    private LlmClient llmClient;

    private QueryService queryService;

    @BeforeEach
    void setUp() {
        final RagnarokProperties properties = new RagnarokProperties();
        properties.setTopK(5);
        queryService = new QueryService(vectorSearchClient, llmClient, properties);
    }

    @Test
    void shouldReturnQueryResponseWithAnswer() {
        // Arrange
        final DocumentChunk chunk = new DocumentChunk("id1", "Relevant content about the topic", 0, "doc1", "test.txt");
        final ChunkSearchResult searchResult = new ChunkSearchResult(chunk, 0.95);
        when(vectorSearchClient.searchSimilar(anyString(), anyInt())).thenReturn(List.of(searchResult));
        when(llmClient.generate(any())).thenReturn(new GenerationResponse("Generated answer based on context"));

        // Act
        final QueryResponse response = queryService.processQuery(new QueryRequest("What is this about?"));

        // Assert
        assertThat(response).isNotNull();
        assertThat(response.answer()).isEqualTo("Generated answer based on context");
        assertThat(response.question()).isEqualTo("What is this about?");
        assertThat(response.relevantChunks()).hasSize(1);
        assertThat(response.relevantChunks().get(0).id()).isEqualTo("id1");
    }

    @Test
    void shouldThrowExceptionWhenVectorSearchFails() {
        // Arrange
        when(vectorSearchClient.searchSimilar(anyString(), anyInt()))
                .thenThrow(new QueryException("Vector search service unavailable"));

        // Act & Assert
        assertThatThrownBy(() -> queryService.processQuery(new QueryRequest("What is this?")))
                .isInstanceOf(QueryException.class)
                .hasMessageContaining("Vector search service unavailable");
    }
}
