package de.ragnarok.ingestion.controller;

import de.ragnarok.ingestion.service.DeleteService;
import de.ragnarok.ingestion.service.IngestionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
@Tag(name = "Document Ingestion", description = "API for ingesting and managing documents")
public class IngestionController {

    private static final Logger log = LoggerFactory.getLogger(IngestionController.class);

    private final IngestionService ingestionService;
    private final DeleteService deleteService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Ingest a document", description = "Upload a document for text extraction, chunking, and storage")
    public ResponseEntity<Map<String, String>> ingestDocument(
            @RequestParam("file") final MultipartFile file) {
        log.info("Received ingestion request for file: {}", file != null ? file.getOriginalFilename() : "null");
        final String documentId = ingestionService.ingestDocument(file);
        return ResponseEntity.ok(Map.of(
                "documentId", documentId,
                "message", "Document ingested successfully"
        ));
    }

    @DeleteMapping("/{documentId}")
    @Operation(summary = "Delete a document", description = "Delete a document and all its chunks from all storages")
    public ResponseEntity<Map<String, String>> deleteDocument(
            @PathVariable final String documentId) {
        log.info("Received delete request for documentId: {}", documentId);
        deleteService.deleteDocument(documentId);
        return ResponseEntity.ok(Map.of(
                "documentId", documentId,
                "message", "Document deleted successfully"
        ));
    }
}
