package de.ragnarok.ingestion.service;

import de.ragnarok.ingestion.config.IngestionProperties;
import de.ragnarok.ingestion.client.EmbeddingClient;
import de.ragnarok.ingestion.entity.ChunkEntity;
import de.ragnarok.ingestion.entity.DocumentEntity;
import de.ragnarok.ingestion.repository.ChunkRepository;
import de.ragnarok.ingestion.repository.DocumentRepository;
import de.ragnarok.ingestion.store.VectorStorePort;
import de.ragnarok.shared.chunker.Chunker;
import de.ragnarok.shared.dto.ChunkSearchResult;
import de.ragnarok.shared.dto.DocumentChunk;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class IngestionService {

    private static final Logger log = LoggerFactory.getLogger(IngestionService.class);

    private final TextExtractionService textExtractionService;
    private final EmbeddingClient embeddingClient;
    private final VectorStorePort vectorStorePort;
    private final Chunker chunker;
    private final DocumentRepository documentRepository;
    private final ChunkRepository chunkRepository;
    private final IngestionProperties ingestionProperties;

    @Transactional
    public String ingestDocument(final MultipartFile file) {
        log.info("Starting ingestion of document: {}", file != null ? file.getOriginalFilename() : "null");

        final String text = textExtractionService.extractText(file);
        final String documentId = UUID.randomUUID().toString();
        final String documentName = resolveDocumentName(file);
        final String mimeType = file.getContentType();
        final long fileSize = file.getSize();

        final List<DocumentChunk> chunks = chunker.chunk(text, documentId, documentName);
        log.info("Document {} split into {} chunks", documentId, chunks.size());

        storeChunksInAllStorages(chunks);

        documentRepository.save(DocumentEntity.builder()
                .id(documentId)
                .filename(documentName)
                .fileSize(fileSize)
                .mimeType(mimeType)
                .chunkCount(chunks.size())
                .status(DocumentEntity.STATUS_COMPLETED)
                .uploadTimestamp(LocalDateTime.now())
                .build());

        log.info("Successfully ingested document {} with {} chunks", documentId, chunks.size());
        return documentId;
    }

    public List<ChunkSearchResult> searchSimilarChunks(final String query, final int topK) {
        log.info("Searching for similar chunks for query of length {}", query != null ? query.length() : 0);
        final List<Float> queryEmbedding = embeddingClient.createEmbedding(query);
        return vectorStorePort.findSimilar(queryEmbedding, topK);
    }

    private void storeChunksInAllStorages(final List<DocumentChunk> chunks) {
        for (final DocumentChunk chunk : chunks) {
            final List<Float> denseEmbedding = embeddingClient.createEmbedding(chunk.content());
            vectorStorePort.store(chunk, denseEmbedding);

            chunkRepository.save(ChunkEntity.builder()
                    .id(chunk.id())
                    .documentId(chunk.documentId())
                    .chunkIndex(chunk.index())
                    .content(chunk.content())
                    .createdAt(LocalDateTime.now())
                    .build());

            log.debug("Stored chunk {} of document {}", chunk.index(), chunk.documentId());
        }
    }

    private String resolveDocumentName(final MultipartFile file) {
        return file.getOriginalFilename() != null ? file.getOriginalFilename() : "unknown";
    }
}
