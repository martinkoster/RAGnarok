package de.ragnarok.ingestion.client;

public interface LlmClient {
    String generate(String prompt);
}
