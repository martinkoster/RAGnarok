package de.ragnarok.ingestion.exception;

public class DocumentProcessingException extends RuntimeException {

    public DocumentProcessingException(final String message) {
        super(message);
    }

    public DocumentProcessingException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
