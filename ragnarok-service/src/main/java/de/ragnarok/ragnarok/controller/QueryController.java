package de.ragnarok.ragnarok.controller;

import de.ragnarok.ragnarok.service.QueryService;
import de.ragnarok.shared.dto.QueryRequest;
import de.ragnarok.shared.dto.QueryResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/query")
@RequiredArgsConstructor
@Tag(name = "RAG Query", description = "API for performing RAG queries")
public class QueryController {

    private static final Logger log = LoggerFactory.getLogger(QueryController.class);

    private final QueryService queryService;

    @PostMapping
    @Operation(summary = "Process a RAG query", description = "Submit a question to be answered using Retrieval-Augmented Generation")
    public ResponseEntity<QueryResponse> processQuery(@RequestBody final QueryRequest request) {
        log.info("Received query request");
        final QueryResponse response = queryService.processQuery(request);
        return ResponseEntity.ok(response);
    }
}
