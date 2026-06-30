package io.github.madamanu.ownable.core.engine;

import java.util.Objects;

/**
 * Immutable record representing the outcome of an authorization check.
 *
 * <p>A decision is produced for BOTH outcomes - allow and deny - so that denial is
 * a first-class, recordable result rather than something signalled only by an
 * exception. For denials it can optionally carry the {@code resource} that was
 * being accessed and the {@code action} attempted.
 */
public record AuthorizationDecision(
        boolean allowed,
        String reason,
        Object resource,
        String action
) {
    public AuthorizationDecision {
        Objects.requireNonNull(reason, "reason cannot be null");
    }

    /**
     * Create an allowed decision with a reason.
     */
    public static AuthorizationDecision allowed(String reason) {
        return new AuthorizationDecision(true, reason, null, null);
    }

    /**
     * Create a denied decision with a reason.
     */
    public static AuthorizationDecision denied(String reason) {
        return new AuthorizationDecision(false, reason, null, null);
    }

    /**
     * Create a denied decision with a reason and the resource/action context.
     */
    public static AuthorizationDecision denied(String reason, Object resource, String action) {
        return new AuthorizationDecision(false, reason, resource, action);
    }

    /**
     * Check if authorization is allowed.
     */
    public boolean isAllowed() {
        return allowed;
    }

    /**
     * Check if authorization is denied.
     */
    public boolean isDenied() {
        return !allowed;
    }

    @Override
    public String toString() {
        return "AuthorizationDecision{" +
                "allowed=" + allowed +
                ", reason='" + reason + '\'' +
                ", action='" + action + '\'' +
                '}';
    }
}

