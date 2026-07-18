package de.ragnarok.ingestion.service;

import de.ragnarok.ingestion.entity.DocumentEntity;
import de.ragnarok.ingestion.repository.DocumentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DocumentServiceTest {

    @Mock
    private DocumentRepository documentRepository;

    private DocumentService documentService;

    @BeforeEach
    void setUp() {
        documentService = new DocumentService(documentRepository);
    }

    @Test
    void shouldReturnPagedDocumentsWithNoSearch() {
        final DocumentEntity doc = DocumentEntity.builder()
                .id("doc-1")
                .filename("alpha.pdf")
                .fileSize(1024L)
                .chunkCount(3)
                .status("COMPLETED")
                .uploadTimestamp(LocalDateTime.now())
                .build();
        final Page<DocumentEntity> mockPage = new PageImpl<>(List.of(doc));
        when(documentRepository.findAll(any(Pageable.class))).thenReturn(mockPage);

        final Page<DocumentEntity> result = documentService.listDocuments(null, 0, 20);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getFilename()).isEqualTo("alpha.pdf");
    }

    @Test
    void shouldReturnPagedDocumentsWithSearch() {
        final Page<DocumentEntity> mockPage = new PageImpl<>(List.of());
        when(documentRepository.findByFilenameOrSummaryContaining(eq("report"), any(Pageable.class)))
                .thenReturn(mockPage);

        final Page<DocumentEntity> result = documentService.listDocuments("report", 0, 20);

        assertThat(result.getContent()).isEmpty();
    }

    @Test
    void shouldCallFindAllWhenSearchIsBlank() {
        final Page<DocumentEntity> mockPage = new PageImpl<>(List.of());
        when(documentRepository.findAll(any(Pageable.class))).thenReturn(mockPage);

        final Page<DocumentEntity> result = documentService.listDocuments("   ", 0, 20);

        assertThat(result).isNotNull();
    }

    @Test
    void shouldReturnDocumentCount() {
        when(documentRepository.count()).thenReturn(42L);

        final Map<String, Long> stats = documentService.getStats();

        assertThat(stats).containsEntry("totalDocuments", 42L);
    }
}
