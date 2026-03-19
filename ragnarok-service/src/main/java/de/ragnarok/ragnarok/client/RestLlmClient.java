package de.ragnarok.ragnarok.client;

import de.ragnarok.ragnarok.exception.QueryException;
import de.ragnarok.shared.dto.GenerationRequest;
import de.ragnarok.shared.dto.GenerationResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@RequiredArgsConstructor
public class RestLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(RestLlmClient.class);

    private final RestClient llmRestClient;

    @Override
    public GenerationResponse generate(final GenerationRequest request) {
        log.info("Sending generation request to LLM service");
        try {
            final GenerationResponse response = llmRestClient.post()
                    .uri("/api/generate")
                    .body(request)
                    .retrieve()
                    .body(GenerationResponse.class);
            if (response == null) {
                throw new QueryException("LLM service returned null response");
            }
            log.info("Received generation response from LLM service");
            return response;
        } catch (RestClientException e) {
            log.error("Failed to call LLM service", e);
            throw new QueryException("Failed to call LLM service: " + e.getMessage(), e);
        }
    }
}
