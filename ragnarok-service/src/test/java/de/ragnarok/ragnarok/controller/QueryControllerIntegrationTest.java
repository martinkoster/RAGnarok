package de.ragnarok.ragnarok.controller;

import de.ragnarok.ragnarok.client.LlmClient;
import de.ragnarok.ragnarok.client.VectorSearchClient;
import de.ragnarok.shared.dto.ChunkSearchResult;
import de.ragnarok.shared.dto.DocumentChunk;
import de.ragnarok.shared.dto.GenerationResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class QueryControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private VectorSearchClient vectorSearchClient;

    @MockBean
    private LlmClient llmClient;

    @Test
    void shouldReturn200ForValidQuery() throws Exception {
        // Arrange
        final DocumentChunk chunk = new DocumentChunk("id1", "Some relevant content", 0, "doc1", "test.txt");
        final ChunkSearchResult searchResult = new ChunkSearchResult(chunk, 0.9);
        when(vectorSearchClient.searchSimilar(anyString(), anyInt())).thenReturn(List.of(searchResult));
        when(llmClient.generate(any())).thenReturn(new GenerationResponse("This is the answer"));

        // Act
        final MvcResult result = mockMvc.perform(post("/api/query")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"test?\"}"))
                .andExpect(status().isOk())
                .andReturn();

        // Assert
        final String responseBody = result.getResponse().getContentAsString();
        assertThat(responseBody).contains("answer");
        assertThat(responseBody).contains("This is the answer");
    }

    @Test
    void shouldReturn400ForEmptyQuestion() throws Exception {
        // Arrange
        // (empty question provided)

        // Act
        final MvcResult result = mockMvc.perform(post("/api/query")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"\"}"))
                .andExpect(status().isBadRequest())
                .andReturn();

        // Assert
        final String responseBody = result.getResponse().getContentAsString();
        assertThat(responseBody).isNotEmpty();
    }
}
