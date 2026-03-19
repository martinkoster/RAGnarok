package de.ragnarok.ingestion.service;

import de.ragnarok.ingestion.client.EmbeddingClient;
import de.ragnarok.ingestion.config.IngestionProperties;
import de.ragnarok.ingestion.store.VectorStorePort;
import de.ragnarok.shared.dto.ChunkSearchResult;
import de.ragnarok.shared.dto.DocumentChunk;
import de.ragnarok.shared.util.ChunkingUtil;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class IngestionService {

    private static final Logger log = LoggerFactory.getLogger(IngestionService.class);

    private final TextExtractionService textExtractionService;
    private final EmbeddingClient embeddingClient;
    private final VectorStorePort vectorStorePort;
    private final IngestionProperties ingestionProperties;

    public String ingestDocument(final MultipartFile file) {
        log.info("Starting ingestion of document: {}", file != null ? file.getOriginalFilename() : "null");

        final String text = textExtractionService.extractText(file);
        final String documentId = UUID.randomUUID().toString();
        final String documentName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "unknown";

        final List<String> chunkTexts = ChunkingUtil.chunkText(
                text,
                ingestionProperties.getChunkSize(),
                ingestionProperties.getOverlap()
        );

        log.info("Document {} split into {} chunks", documentId, chunkTexts.size());

        for (int i = 0; i < chunkTexts.size(); i++) {
            final String chunkText = chunkTexts.get(i);
            final DocumentChunk chunk = new DocumentChunk(
                    UUID.randomUUID().toString(),
                    chunkText,
                    i,
                    documentId,
                    documentName
            );
            final List<Float> embedding = embeddingClient.createEmbedding(chunkText);
            vectorStorePort.store(chunk, embedding);
            log.debug("Stored chunk {} of document {}", i, documentId);
        }

        log.info("Successfully ingested document {} with {} chunks", documentId, chunkTexts.size());
        return documentId;
    }

    public List<ChunkSearchResult> searchSimilarChunks(final String query, final int topK) {
        log.info("Searching for similar chunks for query of length {}", query != null ? query.length() : 0);
        final List<Float> queryEmbedding = embeddingClient.createEmbedding(query);
        return vectorStorePort.findSimilar(queryEmbedding, topK);
    }
}
