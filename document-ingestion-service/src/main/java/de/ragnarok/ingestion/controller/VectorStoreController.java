package de.ragnarok.ingestion.controller;

import de.ragnarok.ingestion.service.IngestionService;
import de.ragnarok.ingestion.store.VectorStorePort;
import de.ragnarok.shared.dto.ChunkSearchResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/vector")
@RequiredArgsConstructor
@Tag(name = "Vector Store", description = "API for querying the vector store")
public class VectorStoreController {

    private static final Logger log = LoggerFactory.getLogger(VectorStoreController.class);

    private final IngestionService ingestionService;
    private final VectorStorePort vectorStorePort;

    public record VectorSearchRequest(String query, int topK) {}

    @PostMapping("/search")
    @Operation(summary = "Search similar chunks", description = "Find the most similar document chunks for a given query")
    public ResponseEntity<List<ChunkSearchResult>> searchSimilar(
            @RequestBody final VectorSearchRequest request) {
        log.info("Received vector search request with topK={}", request.topK());
        final List<ChunkSearchResult> results = ingestionService.searchSimilarChunks(request.query(), request.topK());
        return ResponseEntity.ok(results);
    }

    @GetMapping("/count")
    @Operation(summary = "Get chunk count", description = "Returns the total number of stored document chunks")
    public ResponseEntity<Map<String, Integer>> getCount() {
        final int count = vectorStorePort.count();
        log.debug("Vector store count requested: {}", count);
        return ResponseEntity.ok(Map.of("count", count));
    }
}
