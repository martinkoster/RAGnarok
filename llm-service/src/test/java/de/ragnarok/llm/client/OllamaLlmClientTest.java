package de.ragnarok.llm.client;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.lang.reflect.Field;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OllamaLlmClientTest {

    @Mock
    private RestClient restClient;

    @Mock
    private RestClient.RequestBodyUriSpec requestBodyUriSpec;

    @Mock
    private RestClient.RequestBodySpec requestBodySpec;

    @Mock
    private RestClient.ResponseSpec responseSpec;

    private OllamaLlmClient client;

    @BeforeEach
    void setUp() throws Exception {
        client = new OllamaLlmClient("http://localhost:11434", "llama3.2");
        // Inject mock RestClient via reflection since it is created internally via RestClient.create()
        final Field field = OllamaLlmClient.class.getDeclaredField("restClient");
        field.setAccessible(true);
        field.set(client, restClient);
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldThrowWhenOllamaReturnsNullResponse() {
        // Arrange
        when(restClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.body(any(Object.class))).thenReturn(requestBodySpec);
        when(requestBodySpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.body(any(Class.class))).thenReturn(null);

        // Act & Assert
        assertThatThrownBy(() -> client.generate("test prompt"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("empty response");
    }

    @Test
    void shouldThrowWhenRestClientFails() {
        // Arrange
        when(restClient.post()).thenThrow(new RestClientException("connection timeout"));

        // Act & Assert
        assertThatThrownBy(() -> client.generate("test prompt"))
                .isInstanceOf(RestClientException.class);
    }
}
