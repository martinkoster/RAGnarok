package de.ragnarok.ingestion.service;

import de.ragnarok.ingestion.client.EmbeddingClient;
import de.ragnarok.ingestion.client.LlmClient;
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
import static org.mockito.Mockito.inOrder;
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
    private LlmClient llmClient;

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
                llmClient,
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

        // Document must be saved before chunks to satisfy the FK constraint
        final var order = inOrder(documentRepository, chunkRepository, vectorStorePort);
        final ArgumentCaptor<DocumentEntity> docCaptor = ArgumentCaptor.forClass(DocumentEntity.class);
        order.verify(documentRepository, times(1)).save(docCaptor.capture());
        order.verify(vectorStorePort, times(1)).store(eq(mockChunk), any());
        final ArgumentCaptor<ChunkEntity> chunkCaptor = ArgumentCaptor.forClass(ChunkEntity.class);
        order.verify(chunkRepository, times(1)).save(chunkCaptor.capture());

        assertThat(docCaptor.getValue().getFilename()).isEqualTo("test.txt");
        assertThat(docCaptor.getValue().getStatus()).isEqualTo(DocumentEntity.STATUS_COMPLETED);
        assertThat(chunkCaptor.getValue().getContent()).isEqualTo("some text content");
        assertThat(chunkCaptor.getValue().getChunkIndex()).isZero();
    }

    @Test
    void shouldSaveDocumentBeforeChunksTosatisfyForeignKeyConstraint() {
        // Arrange
        final MockMultipartFile file = new MockMultipartFile(
                "file", "contract.pdf", "application/pdf", "contract text".getBytes());
        final DocumentChunk chunk0 = new DocumentChunk("c0", "contract text", 0, "doc-id", "contract.pdf");
        final DocumentChunk chunk1 = new DocumentChunk("c1", "more text", 1, "doc-id", "contract.pdf");

        when(textExtractionService.extractText(any())).thenReturn("contract text more text");
        when(chunker.chunk(anyString(), anyString(), eq("contract.pdf"))).thenReturn(List.of(chunk0, chunk1));
        when(embeddingClient.createEmbedding(anyString())).thenReturn(buildMockEmbedding());
        when(documentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(chunkRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Act
        ingestionService.ingestDocument(file);

        // Assert: document row must be inserted before any chunk row or vector store entry
        // to satisfy the FK constraint "fk_chunks_document" (chunks.document_id → documents.id)
        final var order = inOrder(documentRepository, vectorStorePort, chunkRepository);
        order.verify(documentRepository).save(any(DocumentEntity.class));
        order.verify(vectorStorePort).store(eq(chunk0), any());
        order.verify(chunkRepository).save(any(ChunkEntity.class));
        order.verify(vectorStorePort).store(eq(chunk1), any());
        order.verify(chunkRepository).save(any(ChunkEntity.class));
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
