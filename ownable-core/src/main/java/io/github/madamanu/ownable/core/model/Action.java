package io.github.madamanu.ownable.core.model;

import io.github.madamanu.ownable.core.exception.ErrorCodes;
import io.github.madamanu.ownable.core.exception.OwnableFailedToValidateException;

/**
 * Represents the type of action being performed on an existing protected resource.
 * 
 * <p><b>Design note:</b> CREATE is intentionally omitted. When a resource is created,
 * there is no existing resource instance to authorize against. Creation authorization
 * belongs to the endpoint layer via Spring Security @PreAuthorize (e.g., role-based
 * "can any ADMIN create posts?" checks). Ownable handles instance-level authorization
 * only (e.g., "can THIS user access THIS post?").</p>
 * 
 * <p>The lifecycle coordination:
 * <ol>
 *   <li>Spring Security: "Does current user have ADMIN role?" → @PreAuthorize</li>
 *   <li>Application: Create instance with current user as owner</li>
 *   <li>Ownable: For READ/UPDATE/DELETE → "Does current user own this instance?"</li>
 * </ol>
 * </p>
 * 
 * See the Ownable example application for a concrete pattern.
 */
public enum Action {
    READ("read"),
    UPDATE("update"),
    DELETE("delete");

    private final String value;

    Action(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static Action fromString(String value) {
        for (Action action : Action.values()) {
            if (action.value.equalsIgnoreCase(value)) {
                return action;
            }
        }
        throw new OwnableFailedToValidateException(
                ErrorCodes.UNSUPPORTED_ACTION,
                "Unknown action: " + value
        );
    }
}

