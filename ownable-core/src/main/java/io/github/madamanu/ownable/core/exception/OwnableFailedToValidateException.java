package io.github.madamanu.ownable.core.exception;

/**
 * Signals invalid caller-provided input values.
 */
public class OwnableFailedToValidateException extends OwnableFailureException {

    public OwnableFailedToValidateException(ErrorCodes code, String message) {
        super(code, message);
    }

    public OwnableFailedToValidateException(ErrorCodes code, String message, Throwable cause) {
        super(code, message, cause);
    }
}



