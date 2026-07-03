package io.github.madamanu.ownable.core.exception;

import java.util.Objects;

/**
 * Base unchecked exception for all Ownable failures.
 *
 * <p>Every Ownable exception carries a stable error code that can be used for
 * diagnostics, dashboards, and support runbooks.
 */
public abstract class OwnableFailureException extends RuntimeException {

    private final String code;

    protected OwnableFailureException(ErrorCodes code, String message) {
        super("[" + Objects.requireNonNull(code, "code cannot be null").code() + "] " +
                Objects.requireNonNull(message, "message cannot be null"));
        this.code = code.code();
    }

    protected OwnableFailureException(ErrorCodes code, String message, Throwable cause) {
        super("[" + Objects.requireNonNull(code, "code cannot be null").code() + "] " +
                Objects.requireNonNull(message, "message cannot be null"), cause);
        this.code = code.code();
    }

    public String getCode() {
        return code;
    }
}


