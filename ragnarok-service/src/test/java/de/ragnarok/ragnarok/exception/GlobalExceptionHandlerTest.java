package de.ragnarok.ragnarok.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void shouldReturn503ForQueryException() {
        // Arrange
        final QueryException ex = new QueryException("Vector store unavailable");

        // Act
        final ResponseEntity<GlobalExceptionHandler.ErrorResponse> response =
                handler.handleQueryException(ex);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().error()).isEqualTo("QUERY_ERROR");
        assertThat(response.getBody().message()).isEqualTo("Vector store unavailable");
    }

    @Test
    void shouldReturn400ForIllegalArgumentException() {
        // Arrange
        final IllegalArgumentException ex = new IllegalArgumentException("Bad input");

        // Act
        final ResponseEntity<GlobalExceptionHandler.ErrorResponse> response =
                handler.handleIllegalArgumentException(ex);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().error()).isEqualTo("INVALID_ARGUMENT");
        assertThat(response.getBody().message()).isEqualTo("Bad input");
    }

    @Test
    void shouldReturn500ForGenericException() {
        // Arrange
        final Exception ex = new RuntimeException("Unexpected failure");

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
