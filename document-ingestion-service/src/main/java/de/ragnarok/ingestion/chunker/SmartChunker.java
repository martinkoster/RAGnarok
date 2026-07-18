package de.ragnarok.ingestion.chunker;

import de.ragnarok.ingestion.config.IngestionProperties;
import de.ragnarok.shared.chunker.Chunker;
import de.ragnarok.shared.dto.DocumentChunk;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class SmartChunker implements Chunker {

    private final IngestionProperties ingestionProperties;

    @Override
    public List<DocumentChunk> chunk(final String text, final String documentId, final String documentName) {
        if (text == null || text.isBlank()) {
            return List.of();
        }

        final List<String> sentences = extractAllSentences(text);
        final List<String> chunkTexts = groupSentencesWithOverlap(sentences);

        final List<DocumentChunk> chunks = new ArrayList<>(chunkTexts.size());
        for (int i = 0; i < chunkTexts.size(); i++) {
            chunks.add(new DocumentChunk(
                    UUID.randomUUID().toString(),
                    chunkTexts.get(i),
                    i,
                    documentId,
                    documentName
            ));
        }
        return chunks;
    }

    private List<String> extractAllSentences(final String text) {
        final List<String> sentences = new ArrayList<>();
        final String[] paragraphs = text.split("\\n\\n+");

        for (final String paragraph : paragraphs) {
            final String trimmed = paragraph.strip();
            if (!trimmed.isBlank()) {
                sentences.addAll(splitParagraphIntoSentences(trimmed));
            }
        }
        return sentences;
    }

    private List<String> splitParagraphIntoSentences(final String paragraph) {
        final BreakIterator sentenceBreaker = BreakIterator.getSentenceInstance(Locale.getDefault());
        sentenceBreaker.setText(paragraph);

        final List<String> sentences = new ArrayList<>();
        int start = sentenceBreaker.first();
        for (int end = sentenceBreaker.next(); end != BreakIterator.DONE; end = sentenceBreaker.next()) {
            final String sentence = paragraph.substring(start, end).strip();
            if (!sentence.isBlank()) {
                sentences.add(sentence);
            }
            start = end;
        }
        return sentences;
    }

    private List<String> groupSentencesWithOverlap(final List<String> sentences) {
        if (sentences.isEmpty()) {
            return List.of();
        }

        final int maxChunkSize = ingestionProperties.getSmartChunking().getMaxChunkSize();
        final int overlapSentences = ingestionProperties.getSmartChunking().getOverlapSentences();
        final List<String> chunks = new ArrayList<>();
        int i = 0;

        while (i < sentences.size()) {
            final int chunkEndIndex = buildChunkEndIndex(sentences, i, maxChunkSize);
            final String chunkText = joinSentences(sentences, i, chunkEndIndex);
            chunks.add(chunkText);

            final int nextStart = chunkEndIndex - overlapSentences;
            i = nextStart > i ? nextStart : i + 1;
        }

        return chunks;
    }

    private int buildChunkEndIndex(final List<String> sentences, final int startIndex, final int maxChunkSize) {
        int charCount = 0;
        int j = startIndex;

        while (j < sentences.size()) {
            final int sentenceLength = sentences.get(j).length();
            final int separator = j > startIndex ? 1 : 0;

            if (charCount + separator + sentenceLength > maxChunkSize && j > startIndex) {
                break;
            }
            charCount += separator + sentenceLength;
            j++;
        }

        return j;
    }

    private String joinSentences(final List<String> sentences, final int fromIndex, final int toIndex) {
        return String.join(" ", sentences.subList(fromIndex, toIndex));
    }
}
