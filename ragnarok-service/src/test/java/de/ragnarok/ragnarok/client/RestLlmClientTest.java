package de.ragnarok.ragnarok.client;

import de.ragnarok.ragnarok.exception.QueryException;
import de.ragnarok.shared.dto.GenerationRequest;
import de.ragnarok.shared.dto.GenerationResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RestLlmClientTest {

    @Mock
    private RestClient restClient;

    @Mock
    private RestClient.RequestBodyUriSpec requestBodyUriSpec;

    @Mock
    private RestClient.RequestBodySpec requestBodySpec;

    @Mock
    private RestClient.ResponseSpec responseSpec;

    private RestLlmClient restLlmClient;

    @BeforeEach
    void setUp() {
        restLlmClient = new RestLlmClient(restClient);
    }

    private void stubRestClientChain() {
        when(restClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.body(any(Object.class))).thenReturn(requestBodySpec);
        when(requestBodySpec.retrieve()).thenReturn(responseSpec);
    }

    @Test
    void shouldReturnGenerationResponseOnSuccess() {
        // Arrange
        stubRestClientChain();
        when(responseSpec.body(GenerationResponse.class))
                .thenReturn(new GenerationResponse("Paris is the capital of France."));
        final GenerationRequest request = new GenerationRequest("What is the capital of France?", List.of());

        // Act
        final GenerationResponse response = restLlmClient.generate(request);

        // Assert
        assertThat(response).isNotNull();
        assertThat(response.generatedText()).isEqualTo("Paris is the capital of France.");
    }

    @Test
    void shouldThrowQueryExceptionWhenResponseIsNull() {
        // Arrange
        stubRestClientChain();
        when(responseSpec.body(GenerationResponse.class)).thenReturn(null);
        final GenerationRequest request = new GenerationRequest("test prompt", List.of());

        // Act & Assert
        assertThatThrownBy(() -> restLlmClient.generate(request))
                .isInstanceOf(QueryException.class)
                .hasMessageContaining("null response");
    }

    @Test
    void shouldThrowQueryExceptionWhenRestClientFails() {
        // Arrange
        when(restClient.post()).thenThrow(new RestClientException("connection refused"));
        final GenerationRequest request = new GenerationRequest("test prompt", List.of());

        // Act & Assert
        assertThatThrownBy(() -> restLlmClient.generate(request))
                .isInstanceOf(QueryException.class)
                .hasMessageContaining("Failed to call LLM service");
    }
}
