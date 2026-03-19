package de.ragnarok.ragnarok.exception;

public class QueryException extends RuntimeException {

    public QueryException(final String message) {
        super(message);
    }

    public QueryException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
