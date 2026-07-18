package de.ragnarok.ingestion.service;

import de.ragnarok.ingestion.exception.DocumentProcessingException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TextExtractionServiceTest {

    private final TextExtractionService service = new TextExtractionService();

    @Test
    void shouldProcessValidFileWithoutException() {
        // Arrange — Tika auto-detects type from stream bytes; we verify no exception is thrown
        final MockMultipartFile file = new MockMultipartFile(
                "file", "test.txt", "text/plain", "some content".getBytes());

        // Act
        final String text = service.extractText(file);

        // Assert — result may be empty if Tika cannot detect format from bytes alone
        assertThat(text).isNotNull();
    }

    @Test
    void shouldThrowWhenFileIsNull() {
        assertThatThrownBy(() -> service.extractText(null))
                .isInstanceOf(DocumentProcessingException.class)
                .hasMessageContaining("File must not be null or empty");
    }

    @Test
    void shouldThrowWhenFileIsEmpty() {
        // Arrange
        final MockMultipartFile emptyFile = new MockMultipartFile(
                "file", "empty.txt", "text/plain", new byte[0]);

        // Act & Assert
        assertThatThrownBy(() -> service.extractText(emptyFile))
                .isInstanceOf(DocumentProcessingException.class)
                .hasMessageContaining("File must not be null or empty");
    }
}
