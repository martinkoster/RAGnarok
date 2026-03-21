package de.ragnarok.ingestion.controller;

import de.ragnarok.ingestion.client.EmbeddingClient;
import de.ragnarok.ingestion.repository.ChunkRepository;
import de.ragnarok.ingestion.repository.DocumentRepository;
import de.ragnarok.ingestion.store.VectorStorePort;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class IngestionControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private VectorStorePort vectorStorePort;

    @MockBean
    private EmbeddingClient embeddingClient;

    @MockBean
    private DocumentRepository documentRepository;

    @MockBean
    private ChunkRepository chunkRepository;

    @Test
    void shouldReturn422WhenFileIsEmpty() throws Exception {
        // Arrange
        final MockMultipartFile emptyFile = new MockMultipartFile(
                "file", "test.txt", "text/plain", new byte[0]);

        // Act
        final MvcResult result = mockMvc.perform(multipart("/api/documents").file(emptyFile))
                .andExpect(status().isUnprocessableEntity())
                .andReturn();

        // Assert
        final String responseBody = result.getResponse().getContentAsString();
        assertThat(responseBody).isNotEmpty();
    }

    @Test
    void shouldReturn200WhenVectorCountRequested() throws Exception {
        // Act
        final MvcResult result = mockMvc.perform(get("/api/vector/count"))
                .andExpect(status().isOk())
                .andReturn();

        // Assert
        final String responseBody = result.getResponse().getContentAsString();
        assertThat(responseBody).contains("count");
    }
}
