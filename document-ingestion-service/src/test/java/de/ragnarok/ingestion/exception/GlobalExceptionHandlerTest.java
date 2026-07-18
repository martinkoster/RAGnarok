package de.ragnarok.ingestion.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void shouldReturn422ForDocumentProcessingException() {
        // Arrange
        final DocumentProcessingException ex = new DocumentProcessingException("Could not extract text");

        // Act
        final ResponseEntity<GlobalExceptionHandler.ErrorResponse> response =
                handler.handleDocumentProcessingException(ex);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().error()).isEqualTo("DOCUMENT_PROCESSING_ERROR");
        assertThat(response.getBody().message()).isEqualTo("Could not extract text");
    }

    @Test
    void shouldReturn400ForIllegalArgumentException() {
        // Arrange
        final IllegalArgumentException ex = new IllegalArgumentException("Invalid input");

        // Act
        final ResponseEntity<GlobalExceptionHandler.ErrorResponse> response =
                handler.handleIllegalArgumentException(ex);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().error()).isEqualTo("INVALID_ARGUMENT");
        assertThat(response.getBody().message()).isEqualTo("Invalid input");
    }

    @Test
    void shouldReturn500ForGenericException() {
        // Arrange
        final Exception ex = new RuntimeException("Something went wrong");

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
