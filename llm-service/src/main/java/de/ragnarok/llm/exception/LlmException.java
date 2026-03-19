package de.ragnarok.llm.exception;

public class LlmException extends RuntimeException {

    public LlmException(final String message) {
        super(message);
    }

    public LlmException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
