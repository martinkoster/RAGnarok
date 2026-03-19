package de.ragnarok.llm.controller;

import de.ragnarok.llm.client.OllamaLlmClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class LlmControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private OllamaLlmClient ollamaLlmClient;

    @Test
    void shouldReturn200ForValidGenerationRequest() throws Exception {
        // Arrange
        when(ollamaLlmClient.generate(anyString())).thenReturn("Paris is the capital of France.");
        final String requestBody = "{\"prompt\": \"What is the capital of France?\", \"context\": [\"France is a country in Europe\"]}";

        // Act
        final MvcResult result = mockMvc.perform(post("/api/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andReturn();

        // Assert
        final String responseBody = result.getResponse().getContentAsString();
        assertThat(responseBody).contains("generatedText");
        assertThat(responseBody).contains("Paris");
    }

    @Test
    void shouldReturn400ForNullPrompt() throws Exception {
        // Arrange
        final String requestBody = "{\"prompt\": null, \"context\": []}";

        // Act
        final MvcResult result = mockMvc.perform(post("/api/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andReturn();

        // Assert
        final String responseBody = result.getResponse().getContentAsString();
        assertThat(responseBody).contains("INVALID_ARGUMENT");
    }
}
