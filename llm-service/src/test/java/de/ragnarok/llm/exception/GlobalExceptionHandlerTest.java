package de.ragnarok.llm.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void shouldReturn503ForLlmException() {
        // Arrange
        final LlmException ex = new LlmException("Model not loaded");

        // Act
        final ResponseEntity<GlobalExceptionHandler.ErrorResponse> response =
                handler.handleLlmException(ex);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().error()).isEqualTo("LLM_ERROR");
        assertThat(response.getBody().message()).isEqualTo("Model not loaded");
    }

    @Test
    void shouldReturn400ForIllegalArgumentException() {
        // Arrange
        final IllegalArgumentException ex = new IllegalArgumentException("Blank prompt");

        // Act
        final ResponseEntity<GlobalExceptionHandler.ErrorResponse> response =
                handler.handleIllegalArgumentException(ex);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().error()).isEqualTo("INVALID_ARGUMENT");
        assertThat(response.getBody().message()).isEqualTo("Blank prompt");
    }

    @Test
    void shouldReturn500ForGenericException() {
        // Arrange
        final Exception ex = new RuntimeException("Unhandled error");

        // Act
        final ResponseEntity<GlobalExceptionHandler.ErrorResponse> response =
                handler.handleGenericException(ex);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().error()).isEqualTo("INTERNAL_SERVER_ERROR");
        assertThat(response.getBody().message()).isEqualTo("An unexpected error occurred");
    }
}
