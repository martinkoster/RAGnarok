package de.ragnarok.ingestion.service;

import de.ragnarok.ingestion.client.EmbeddingClient;
import de.ragnarok.ingestion.config.IngestionProperties;
import de.ragnarok.ingestion.store.VectorStorePort;
import de.ragnarok.shared.dto.DocumentChunk;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IngestionServiceTest {

    @Mock
    private TextExtractionService textExtractionService;

    @Mock
    private EmbeddingClient embeddingClient;

    @Mock
    private VectorStorePort vectorStorePort;

    private IngestionService ingestionService;

    @BeforeEach
    void setUp() {
        final IngestionProperties properties = new IngestionProperties();
        properties.setChunkSize(100);
        properties.setOverlap(10);
        properties.setTopK(5);
        ingestionService = new IngestionService(textExtractionService, embeddingClient, vectorStorePort, properties);
    }

    @Test
    void shouldIngestDocumentSuccessfully() {
        // Arrange
        final MockMultipartFile file = new MockMultipartFile(
                "file", "test.txt", "text/plain", "some text content".getBytes());
        final List<Float> mockEmbedding = new ArrayList<>();
        for (int i = 0; i < 384; i++) {
            mockEmbedding.add(0.1f);
        }
        when(textExtractionService.extractText(any())).thenReturn("some text content");
        when(embeddingClient.createEmbedding(anyString())).thenReturn(mockEmbedding);

        // Act
        final String documentId = ingestionService.ingestDocument(file);

        // Assert
        assertThat(documentId).isNotNull().isNotBlank();
        verify(embeddingClient, times(1)).createEmbedding(anyString());
        final ArgumentCaptor<DocumentChunk> chunkCaptor = ArgumentCaptor.forClass(DocumentChunk.class);
        verify(vectorStorePort, times(1)).store(chunkCaptor.capture(), any());
        assertThat(chunkCaptor.getValue().documentName()).isEqualTo("test.txt");
        assertThat(chunkCaptor.getValue().content()).isEqualTo("some text content");
    }

    @Test
    void shouldThrowExceptionWhenFileIsNull() {
        // Arrange
        when(textExtractionService.extractText(null))
                .thenThrow(new de.ragnarok.ingestion.exception.DocumentProcessingException("File must not be null or empty"));

        // Act & Assert
        assertThatThrownBy(() -> ingestionService.ingestDocument(null))
                .isInstanceOf(de.ragnarok.ingestion.exception.DocumentProcessingException.class);
    }
}
