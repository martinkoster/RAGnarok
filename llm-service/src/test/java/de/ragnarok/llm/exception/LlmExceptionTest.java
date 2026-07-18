package de.ragnarok.llm.exception;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LlmExceptionTest {

    @Test
    void shouldCreateExceptionWithMessage() {
        final LlmException ex = new LlmException("model unavailable");

        assertThat(ex.getMessage()).isEqualTo("model unavailable");
        assertThat(ex.getCause()).isNull();
    }

    @Test
    void shouldCreateExceptionWithMessageAndCause() {
        final Throwable cause = new RuntimeException("connection error");
        final LlmException ex = new LlmException("model unavailable", cause);

        assertThat(ex.getMessage()).isEqualTo("model unavailable");
        assertThat(ex.getCause()).isSameAs(cause);
    }
}
