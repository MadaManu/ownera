package io.github.madamanu.ownable.core.exception;

/**
 * Signals invalid or missing Ownable configuration.
 */
public class OwnableFailedToConfigureException extends OwnableFailureException {

    public OwnableFailedToConfigureException(ErrorCodes code, String message) {
        super(code, message);
    }

    public OwnableFailedToConfigureException(ErrorCodes code, String message, Throwable cause) {
        super(code, message, cause);
    }
}



