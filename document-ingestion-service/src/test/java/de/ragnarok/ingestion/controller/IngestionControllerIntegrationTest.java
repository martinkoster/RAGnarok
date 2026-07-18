package de.ragnarok.ingestion.controller;

import de.ragnarok.ingestion.client.EmbeddingClient;
import de.ragnarok.ingestion.client.LlmClient;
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

import de.ragnarok.ingestion.entity.DocumentEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
    private LlmClient llmClient;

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
    void shouldReturn200WhenDocumentDeleted() throws Exception {
        // Arrange
        final String documentId = "doc-123";

        // Act
        final MvcResult result = mockMvc.perform(delete("/api/documents/" + documentId))
                .andExpect(status().isOk())
                .andReturn();

        // Assert
        final String responseBody = result.getResponse().getContentAsString();
        assertThat(responseBody).contains("documentId");
        assertThat(responseBody).contains(documentId);
    }

    @Test
    void shouldReturnDocumentListWithPaging() throws Exception {
        final DocumentEntity doc = DocumentEntity.builder()
                .id("doc-1")
                .filename("alpha.pdf")
                .fileSize(1024L)
                .chunkCount(2)
                .status("COMPLETED")
                .uploadTimestamp(LocalDateTime.now())
                .build();
        final Page<DocumentEntity> page = new PageImpl<>(List.of(doc));
        when(documentRepository.findAll(any(Pageable.class))).thenReturn(page);

        final MvcResult result = mockMvc.perform(get("/api/documents"))
                .andExpect(status().isOk())
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).contains("alpha.pdf");
    }

    @Test
    void shouldReturnDocumentStats() throws Exception {
        when(documentRepository.count()).thenReturn(7L);

        final MvcResult result = mockMvc.perform(get("/api/documents/stats"))
                .andExpect(status().isOk())
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).contains("totalDocuments");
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
