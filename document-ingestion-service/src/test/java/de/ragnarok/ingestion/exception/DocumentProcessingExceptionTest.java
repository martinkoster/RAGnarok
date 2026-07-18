package de.ragnarok.ingestion.exception;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentProcessingExceptionTest {

    @Test
    void shouldCreateExceptionWithMessage() {
        final DocumentProcessingException ex = new DocumentProcessingException("failed");

        assertThat(ex.getMessage()).isEqualTo("failed");
        assertThat(ex.getCause()).isNull();
    }

    @Test
    void shouldCreateExceptionWithMessageAndCause() {
        final Throwable cause = new RuntimeException("root cause");
        final DocumentProcessingException ex = new DocumentProcessingException("failed", cause);

        assertThat(ex.getMessage()).isEqualTo("failed");
        assertThat(ex.getCause()).isSameAs(cause);
    }
}
