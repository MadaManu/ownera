package io.github.madamanu.ownable.core.owner;

import io.github.madamanu.ownable.core.exception.ErrorCodes;
import io.github.madamanu.ownable.core.exception.OwnableFailedToValidateException;

import java.util.Objects;
import java.util.Optional;

/**
 * Represents the owner ID of a resource.
 * This is a value object that can be compared for equality.
 */
public class OwnerId {

    private final String value;

    public OwnerId(String value) {
        this.value = normalize(value);
    }

    public OwnerId(Object value) {
        this(normalize(value));
    }

    public String getValue() {
        return value;
    }

    public static Optional<OwnerId> tryCreate(Object value) {
        if (value == null) {
            return Optional.empty();
        }

        String normalized = value instanceof OwnerId ownerId ? ownerId.getValue() : value.toString().trim();
        return normalized.isEmpty() ? Optional.empty() : Optional.of(new OwnerId(normalized));
    }

    public static String normalize(Object value) {
        Objects.requireNonNull(value, "value cannot be null");

        if (value instanceof OwnerId ownerId) {
            return ownerId.getValue();
        }

        return normalize(value.toString());
    }

    private static String normalize(String value) {
        String normalized = Objects.requireNonNull(value, "value cannot be null").trim();
        if (normalized.isEmpty()) {
            throw new OwnableFailedToValidateException(ErrorCodes.BLANK_OWNER_ID, "value cannot be blank");
        }
        return normalized;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        OwnerId ownerId = (OwnerId) o;
        return Objects.equals(value, ownerId.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        return value.toString();
    }
}

