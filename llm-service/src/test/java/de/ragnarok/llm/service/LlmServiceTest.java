package de.ragnarok.llm.service;

import de.ragnarok.llm.client.OllamaLlmClient;
import de.ragnarok.shared.dto.GenerationRequest;
import de.ragnarok.shared.dto.GenerationResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LlmServiceTest {

    @Mock
    private OllamaLlmClient ollamaLlmClient;

    @InjectMocks
    private LlmService llmService;

    @Test
    void shouldDelegateToOllamaAndReturnResponse() {
        // Arrange
        final GenerationRequest request = new GenerationRequest(
                "What is RAG?",
                List.of("RAG stands for Retrieval-Augmented Generation")
        );
        when(ollamaLlmClient.generate(anyString())).thenReturn("RAG is a technique that combines retrieval with generation.");

        // Act
        final GenerationResponse response = llmService.generate(request);

        // Assert
        assertThat(response).isNotNull();
        assertThat(response.generatedText()).isEqualTo("RAG is a technique that combines retrieval with generation.");
        verify(ollamaLlmClient).generate(request.prompt());
    }

    @Test
    void shouldThrowExceptionWhenRequestIsNull() {
        assertThatThrownBy(() -> llmService.generate(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Generation request must not be null");
    }

    @Test
    void shouldThrowExceptionWhenPromptIsBlank() {
        final GenerationRequest request = new GenerationRequest("  ", List.of());

        assertThatThrownBy(() -> llmService.generate(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Prompt must not be null or blank");
    }
}
