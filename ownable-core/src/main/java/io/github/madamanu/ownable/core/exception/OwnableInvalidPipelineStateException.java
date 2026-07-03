package io.github.madamanu.ownable.core.exception;

/**
 * Signals an invalid internal state in the Ownable authorization pipeline.
 */
public class OwnableInvalidPipelineStateException extends OwnableFailureException {

    public OwnableInvalidPipelineStateException(ErrorCodes code, String message) {
        super(code, message);
    }

    public OwnableInvalidPipelineStateException(ErrorCodes code, String message, Throwable cause) {
        super(code, message, cause);
    }
}



