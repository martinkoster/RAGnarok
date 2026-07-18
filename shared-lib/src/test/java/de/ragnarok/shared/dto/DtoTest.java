package de.ragnarok.shared.dto;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DtoTest {

    @Test
    void documentChunkShouldExposeAllFields() {
        final DocumentChunk chunk = new DocumentChunk("id-1", "content text", 2, "doc-1", "file.txt");

        assertThat(chunk.id()).isEqualTo("id-1");
        assertThat(chunk.content()).isEqualTo("content text");
        assertThat(chunk.index()).isEqualTo(2);
        assertThat(chunk.documentId()).isEqualTo("doc-1");
        assertThat(chunk.documentName()).isEqualTo("file.txt");
    }

    @Test
    void chunkSearchResultShouldExposeChunkAndScore() {
        final DocumentChunk chunk = new DocumentChunk("id-1", "content", 0, "doc-1", "file.txt");
        final ChunkSearchResult result = new ChunkSearchResult(chunk, 0.87);

        assertThat(result.chunk()).isEqualTo(chunk);
        assertThat(result.similarity()).isEqualTo(0.87);
    }

    @Test
    void generationRequestShouldExposeFields() {
        final List<String> context = List.of("ctx1", "ctx2");
        final GenerationRequest request = new GenerationRequest("What is this?", context);

        assertThat(request.prompt()).isEqualTo("What is this?");
        assertThat(request.context()).containsExactly("ctx1", "ctx2");
    }

    @Test
    void generationResponseShouldExposeGeneratedText() {
        final GenerationResponse response = new GenerationResponse("The answer is 42.");

        assertThat(response.generatedText()).isEqualTo("The answer is 42.");
    }

    @Test
    void queryRequestShouldExposeQuestion() {
        final QueryRequest request = new QueryRequest("What is RAG?");

        assertThat(request.question()).isEqualTo("What is RAG?");
    }

    @Test
    void queryResponseShouldExposeAllFields() {
        final DocumentChunk chunk = new DocumentChunk("id-1", "content", 0, "doc-1", "file.txt");
        final QueryResponse response = new QueryResponse("The answer.", "The question?", List.of(chunk));

        assertThat(response.answer()).isEqualTo("The answer.");
        assertThat(response.question()).isEqualTo("The question?");
        assertThat(response.relevantChunks()).containsExactly(chunk);
    }
}
