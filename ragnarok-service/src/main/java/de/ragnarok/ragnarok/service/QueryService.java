package de.ragnarok.ragnarok.service;

import de.ragnarok.ragnarok.client.LlmClient;
import de.ragnarok.ragnarok.client.VectorSearchClient;
import de.ragnarok.ragnarok.config.RagnarokProperties;
import de.ragnarok.shared.dto.ChunkSearchResult;
import de.ragnarok.shared.dto.DocumentChunk;
import de.ragnarok.shared.dto.GenerationRequest;
import de.ragnarok.shared.dto.GenerationResponse;
import de.ragnarok.shared.dto.QueryRequest;
import de.ragnarok.shared.dto.QueryResponse;
import de.ragnarok.shared.util.PromptBuilder;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class QueryService {

    private static final Logger log = LoggerFactory.getLogger(QueryService.class);

    private final VectorSearchClient vectorSearchClient;
    private final LlmClient llmClient;
    private final RagnarokProperties ragnarokProperties;

    public QueryResponse processQuery(final QueryRequest request) {
        if (request == null || request.question() == null || request.question().isBlank()) {
            throw new IllegalArgumentException("Query request and question must not be null or blank");
        }
        log.info("Processing query: {}", request.question());

        final List<ChunkSearchResult> searchResults = vectorSearchClient.searchSimilar(
                request.question(), ragnarokProperties.getTopK());

        final List<String> contextChunks = searchResults.stream()
                .map(ChunkSearchResult::chunk)
                .map(DocumentChunk::content)
                .toList();

        final List<DocumentChunk> relevantChunks = searchResults.stream()
                .map(ChunkSearchResult::chunk)
                .toList();

        final String prompt = PromptBuilder.buildRagPrompt(request.question(), contextChunks);
        log.debug("Built RAG prompt with {} context chunks", contextChunks.size());

        final GenerationResponse generationResponse = llmClient.generate(
                new GenerationRequest(prompt, contextChunks));

        log.info("Query processed successfully");
        return new QueryResponse(generationResponse.generatedText(), request.question(), relevantChunks);
    }
}
