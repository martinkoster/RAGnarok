package de.ragnarok.ingestion.service;

import de.ragnarok.ingestion.client.EmbeddingClient;
import de.ragnarok.ingestion.entity.ChunkEntity;
import de.ragnarok.ingestion.entity.DocumentEntity;
import de.ragnarok.ingestion.repository.ChunkRepository;
import de.ragnarok.ingestion.repository.DocumentRepository;
import de.ragnarok.ingestion.store.VectorStorePort;
import de.ragnarok.shared.chunker.Chunker;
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
import static org.mockito.ArgumentMatchers.eq;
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

    @Mock
    private Chunker chunker;

    @Mock
    private DocumentRepository documentRepository;

    @Mock
    private ChunkRepository chunkRepository;

    @Mock
    private de.ragnarok.ingestion.config.IngestionProperties ingestionProperties;

    private IngestionService ingestionService;

    @BeforeEach
    void setUp() {
        ingestionService = new IngestionService(
                textExtractionService,
                embeddingClient,
                vectorStorePort,
                chunker,
                documentRepository,
                chunkRepository,
                ingestionProperties
        );
    }

    @Test
    void shouldIngestDocumentAndPersistToAllStorages() {
        // Arrange
        final MockMultipartFile file = new MockMultipartFile(
                "file", "test.txt", "text/plain", "some text content".getBytes());
        final List<Float> mockEmbedding = buildMockEmbedding();
        final DocumentChunk mockChunk = new DocumentChunk(
                "chunk-id-1", "some text content", 0, "doc-id", "test.txt");

        when(textExtractionService.extractText(any())).thenReturn("some text content");
        when(chunker.chunk(anyString(), anyString(), eq("test.txt"))).thenReturn(List.of(mockChunk));
        when(embeddingClient.createEmbedding(anyString())).thenReturn(mockEmbedding);
        when(documentRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(chunkRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        final String documentId = ingestionService.ingestDocument(file);

        // Assert
        assertThat(documentId).isNotNull().isNotBlank();
        verify(vectorStorePort, times(1)).store(eq(mockChunk), any());
        final ArgumentCaptor<ChunkEntity> chunkCaptor = ArgumentCaptor.forClass(ChunkEntity.class);
        verify(chunkRepository, times(1)).save(chunkCaptor.capture());
        assertThat(chunkCaptor.getValue().getContent()).isEqualTo("some text content");
        assertThat(chunkCaptor.getValue().getChunkIndex()).isZero();
        final ArgumentCaptor<DocumentEntity> docCaptor = ArgumentCaptor.forClass(DocumentEntity.class);
        verify(documentRepository, times(1)).save(docCaptor.capture());
        assertThat(docCaptor.getValue().getFilename()).isEqualTo("test.txt");
        assertThat(docCaptor.getValue().getStatus()).isEqualTo(DocumentEntity.STATUS_COMPLETED);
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

    private List<Float> buildMockEmbedding() {
        final List<Float> embedding = new ArrayList<>();
        for (int i = 0; i < 384; i++) {
            embedding.add(0.1f);
        }
        return embedding;
    }
}
