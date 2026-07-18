package de.ragnarok.ingestion.service;

import de.ragnarok.ingestion.repository.ChunkRepository;
import de.ragnarok.ingestion.repository.DocumentRepository;
import de.ragnarok.ingestion.store.VectorStorePort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.inOrder;

@ExtendWith(MockitoExtension.class)
class DeleteServiceTest {

    @Mock
    private VectorStorePort vectorStorePort;

    @Mock
    private ChunkRepository chunkRepository;

    @Mock
    private DocumentRepository documentRepository;

    @InjectMocks
    private DeleteService deleteService;

    @Test
    void shouldDeleteFromAllStoragesInCorrectOrder() {
        // Arrange
        final String documentId = "doc-123";

        // Act
        deleteService.deleteDocument(documentId);

        // Assert — Qdrant first, then PostgreSQL chunks, then PostgreSQL document
        final InOrder order = inOrder(vectorStorePort, chunkRepository, documentRepository);
        order.verify(vectorStorePort).deleteByDocumentId(documentId);
        order.verify(chunkRepository).deleteByDocumentId(documentId);
        order.verify(documentRepository).deleteById(documentId);
    }
}
