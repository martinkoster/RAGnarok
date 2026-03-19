package de.ragnarok.llm.controller;

import de.ragnarok.llm.service.LlmService;
import de.ragnarok.shared.dto.GenerationRequest;
import de.ragnarok.shared.dto.GenerationResponse;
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
@RequestMapping("/api/generate")
@RequiredArgsConstructor
@Tag(name = "LLM Generation", description = "API for generating text using the mock LLM")
public class LlmController {

    private static final Logger log = LoggerFactory.getLogger(LlmController.class);

    private final LlmService llmService;

    @PostMapping
    @Operation(summary = "Generate text", description = "Generate a response based on the provided prompt and context")
    public ResponseEntity<GenerationResponse> generate(@RequestBody final GenerationRequest request) {
        log.info("Received generation request");
        final GenerationResponse response = llmService.generate(request);
        return ResponseEntity.ok(response);
    }
}
