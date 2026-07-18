package de.ragnarok.llm.config;

import de.ragnarok.llm.client.OllamaLlmClient;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LlmConfigTest {

    @Test
    void shouldCreateOllamaLlmClientBean() {
        // Arrange
        final LlmProperties props = new LlmProperties();
        props.setOllamaUrl("http://localhost:11434");
        props.setModel("llama3.2");
        final LlmConfig config = new LlmConfig();

        // Act
        final OllamaLlmClient client = config.ollamaLlmClient(props);

        // Assert
        assertThat(client).isNotNull();
    }
}
