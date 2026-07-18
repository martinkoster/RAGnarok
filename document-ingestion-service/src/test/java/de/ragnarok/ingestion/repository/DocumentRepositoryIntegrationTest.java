package de.ragnarok.ingestion.repository;

import de.ragnarok.ingestion.entity.ChunkEntity;
import de.ragnarok.ingestion.entity.DocumentEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.TestPropertySource;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@TestPropertySource(properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class DocumentRepositoryIntegrationTest {

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private ChunkRepository chunkRepository;

    @Test
    void shouldPersistAndFindDocument() {
        // Arrange
        final DocumentEntity document = buildDocument(UUID.randomUUID().toString());

        // Act
        documentRepository.save(document);
        final Optional<DocumentEntity> found = documentRepository.findById(document.getId());

        // Assert
        assertThat(found).isPresent();
        assertThat(found.get().getFilename()).isEqualTo("report.pdf");
        assertThat(found.get().getStatus()).isEqualTo(DocumentEntity.STATUS_COMPLETED);
        assertThat(found.get().getChunkCount()).isEqualTo(3);
    }

    @Test
    void shouldDeleteChunksByDocumentId() {
        // Arrange
        final String documentId = UUID.randomUUID().toString();
        final DocumentEntity document = buildDocument(documentId);
        documentRepository.save(document);

        chunkRepository.save(buildChunk(documentId, 0));
        chunkRepository.save(buildChunk(documentId, 1));
        chunkRepository.save(buildChunk(documentId, 2));

        assertThat(chunkRepository.findAll()).hasSize(3);

        // Act
        chunkRepository.deleteByDocumentId(documentId);

        // Assert
        assertThat(chunkRepository.findAll()).isEmpty();
        assertThat(documentRepository.findById(documentId)).isPresent();
    }

    @Test
    void shouldDeleteOnlyChunksForGivenDocument() {
        // Arrange
        final String docId1 = UUID.randomUUID().toString();
        final String docId2 = UUID.randomUUID().toString();
        documentRepository.save(buildDocument(docId1));
        documentRepository.save(buildDocument(docId2));

        chunkRepository.save(buildChunk(docId1, 0));
        chunkRepository.save(buildChunk(docId2, 0));
        chunkRepository.save(buildChunk(docId2, 1));

        // Act
        chunkRepository.deleteByDocumentId(docId1);

        // Assert
        final List<ChunkEntity> remaining = chunkRepository.findAll();
        assertThat(remaining).hasSize(2);
        assertThat(remaining).allMatch(c -> c.getDocumentId().equals(docId2));
    }

    @Test
    void shouldFindDocumentsByFilenameSearch() {
        documentRepository.save(buildDocumentWithSummary("doc-a", "annual-report.pdf", "A summary about finance"));
        documentRepository.save(buildDocumentWithSummary("doc-b", "meeting-notes.pdf", "Notes from the team"));

        final PageRequest pageable = PageRequest.of(0, 10, Sort.by("filename"));
        final Page<DocumentEntity> result = documentRepository
                .findByFilenameOrSummaryContaining("annual", pageable);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getFilename()).isEqualTo("annual-report.pdf");
    }

    @Test
    void shouldFindDocumentsBySummarySearch() {
        documentRepository.save(buildDocumentWithSummary("doc-c", "report.pdf", "A finance document"));
        documentRepository.save(buildDocumentWithSummary("doc-d", "overview.pdf", "An HR document"));

        final PageRequest pageable = PageRequest.of(0, 10, Sort.by("filename"));
        final Page<DocumentEntity> result = documentRepository
                .findByFilenameOrSummaryContaining("finance", pageable);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getFilename()).isEqualTo("report.pdf");
    }

    @Test
    void shouldReturnAllDocumentsViaFindAll() {
        documentRepository.save(buildDocument("doc-e"));
        documentRepository.save(buildDocument("doc-f"));

        final PageRequest pageable = PageRequest.of(0, 10, Sort.by("filename"));
        final Page<DocumentEntity> result = documentRepository.findAll(pageable);

        assertThat(result.getTotalElements()).isGreaterThanOrEqualTo(2);
    }

    private DocumentEntity buildDocumentWithSummary(final String id, final String filename, final String summary) {
        return DocumentEntity.builder()
                .id(id)
                .filename(filename)
                .fileSize(1024L)
                .mimeType("application/pdf")
                .chunkCount(1)
                .status(DocumentEntity.STATUS_COMPLETED)
                .uploadTimestamp(LocalDateTime.now())
                .summary(summary)
                .build();
    }

    private DocumentEntity buildDocument(final String documentId) {
        return DocumentEntity.builder()
                .id(documentId)
                .filename("report.pdf")
                .fileSize(102_400L)
                .mimeType("application/pdf")
                .chunkCount(3)
                .status(DocumentEntity.STATUS_COMPLETED)
                .uploadTimestamp(LocalDateTime.now())
                .build();
    }

    private ChunkEntity buildChunk(final String documentId, final int index) {
        return ChunkEntity.builder()
                .id(UUID.randomUUID().toString())
                .documentId(documentId)
                .chunkIndex(index)
                .content("This is chunk content number " + index)
                .createdAt(LocalDateTime.now())
                .build();
    }
}
