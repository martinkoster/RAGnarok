package de.ragnarok.ingestion.service;

import de.ragnarok.ingestion.repository.ChunkRepository;
import de.ragnarok.ingestion.repository.DocumentRepository;
import de.ragnarok.ingestion.store.VectorStorePort;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DeleteService {

    private static final Logger log = LoggerFactory.getLogger(DeleteService.class);

    private final VectorStorePort vectorStorePort;
    private final ChunkRepository chunkRepository;
    private final DocumentRepository documentRepository;

    @Transactional
    public void deleteDocument(final String documentId) {
        log.info("Deleting document {} from all storages", documentId);

        vectorStorePort.deleteByDocumentId(documentId);
        log.debug("Deleted vectors for document {} from Qdrant", documentId);

        chunkRepository.deleteByDocumentId(documentId);
        log.debug("Deleted chunks for document {} from PostgreSQL", documentId);

        documentRepository.deleteById(documentId);
        log.info("Successfully deleted document {} from all storages", documentId);
    }
}
