package de.ragnarok.ingestion.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.RestClient;

public class OllamaLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(OllamaLlmClient.class);

    private final RestClient restClient;
    private final String model;

    public OllamaLlmClient(final String ollamaUrl, final String model) {
        this.restClient = RestClient.create(ollamaUrl);
        this.model = model;
    }

    private record OllamaGenerateRequest(String model, String prompt, boolean stream) {}
    private record OllamaGenerateResponse(String response) {}

    @Override
    public String generate(final String prompt) {
        log.debug("Sending summarisation request to Ollama model '{}', prompt length {}", model, prompt.length());

        final OllamaGenerateResponse ollamaResponse = restClient.post()
                .uri("/api/generate")
                .body(new OllamaGenerateRequest(model, prompt, false))
                .retrieve()
                .body(OllamaGenerateResponse.class);

        if (ollamaResponse == null || ollamaResponse.response() == null) {
            throw new IllegalStateException("Ollama returned an empty response for model: " + model);
        }

        return ollamaResponse.response();
    }
}
