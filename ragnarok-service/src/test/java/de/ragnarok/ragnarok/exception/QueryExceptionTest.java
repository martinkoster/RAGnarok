package de.ragnarok.ragnarok.exception;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class QueryExceptionTest {

    @Test
    void shouldCreateExceptionWithMessage() {
        final QueryException ex = new QueryException("search failed");

        assertThat(ex.getMessage()).isEqualTo("search failed");
        assertThat(ex.getCause()).isNull();
    }

    @Test
    void shouldCreateExceptionWithMessageAndCause() {
        final Throwable cause = new RuntimeException("root cause");
        final QueryException ex = new QueryException("search failed", cause);

        assertThat(ex.getMessage()).isEqualTo("search failed");
        assertThat(ex.getCause()).isSameAs(cause);
    }
}
