package io.github.madamanu.ownable.core.exception;

/**
 * Canonical error codes used by Ownable exceptions.
 */
public enum ErrorCodes {
    UNSUPPORTED_ACTION,
    BLANK_OWNER_ID,
    RESOURCE_NOT_LOADED_BEFORE_OWNER_RESOLUTION,
    CURRENT_SUBJECT_NOT_PROVIDED,
    RESOURCE_OWNER_ID_NOT_RESOLVED,
    RESOURCE_RESOLVER_NOT_REGISTERED,
    OWNERSHIP_CONTEXT_NOT_RESOLVED,
    RESOURCE_ID_NOT_EXTRACTED;

    public String code() {
        return name();
    }
}

