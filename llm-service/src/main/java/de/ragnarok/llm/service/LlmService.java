package de.ragnarok.llm.service;

import de.ragnarok.llm.client.OllamaLlmClient;
import de.ragnarok.shared.dto.GenerationRequest;
import de.ragnarok.shared.dto.GenerationResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LlmService {

    private static final Logger log = LoggerFactory.getLogger(LlmService.class);

    private final OllamaLlmClient ollamaLlmClient;

    public GenerationResponse generate(final GenerationRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Generation request must not be null");
        }
        if (request.prompt() == null || request.prompt().isBlank()) {
            throw new IllegalArgumentException("Prompt must not be null or blank");
        }
        log.info("Generating response for prompt of length {}", request.prompt().length());

        final String generatedText = ollamaLlmClient.generate(request.prompt());

        log.info("Successfully generated response of length {}", generatedText.length());
        return new GenerationResponse(generatedText);
    }
}
