package io.github.madamanu.ownable.core.model;

/**
 * Represents the type of action being performed on a protected resource.
 * The MVP only implements ownership-based authorization.
 * Future versions will use all action types for more granular control.
 */
public enum Action {
    READ("read"),
    CREATE("create"),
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
        throw new IllegalArgumentException("Unknown action: " + value);
    }
}

