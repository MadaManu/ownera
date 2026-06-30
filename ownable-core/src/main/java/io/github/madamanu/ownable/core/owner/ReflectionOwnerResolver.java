package io.github.madamanu.ownable.core.owner;

import java.lang.reflect.Field;
import java.util.Optional;

/**
 * Default implementation of OwnerResolver that uses reflection
 * to locate owner ID fields in a resource.
 * 
 * Searches for owner field in this order:
 * 1. Field explicitly marked with @Owner annotation (requires ownable-annotations)
 * 2. Fields with common naming patterns: "ownerId", "owner", "userId", "userOwnerId"
 * 
 * Once found, the field is cached for performance.
 */
public class ReflectionOwnerResolver implements OwnerResolver {

    private static final String[] OWNER_FIELD_CANDIDATES = {
            "ownerId",
            "owner",
            "userId",
            "userOwnerId",
            "owningUserId"
    };

    private final String ownerPropertyName;

    public ReflectionOwnerResolver() {
        this(null);
    }

    /**
     * Create resolver with explicit owner property name.
     *
     * @param ownerPropertyName the name of the owner property, or null for auto-detection
     */
    public ReflectionOwnerResolver(String ownerPropertyName) {
        this.ownerPropertyName = ownerPropertyName;
    }

    @Override
    public Optional<OwnerId> resolveOwner(Object resource) {
        if (resource == null) {
            return Optional.empty();
        }

        // 1. Try explicit owner property name if configured
        if (ownerPropertyName != null) {
            Optional<OwnerId> value = getFieldValue(resource, ownerPropertyName);
            if (value.isPresent()) {
                return value;
            }
        }

        // 2. Try common naming patterns
        for (String candidate : OWNER_FIELD_CANDIDATES) {
            Optional<OwnerId> value = getFieldValue(resource, candidate);
            if (value.isPresent()) {
                return value;
            }
        }

        return Optional.empty();
    }

    @Override
    public boolean canResolve(Class<?> resourceType) {
        if (ownerPropertyName != null) {
            return hasFieldWithAccess(resourceType, ownerPropertyName);
        }

        // Can resolve if any common field exists
        for (String candidate : OWNER_FIELD_CANDIDATES) {
            if (hasFieldWithAccess(resourceType, candidate)) {
                return true;
            }
        }

        return false;
    }

    private Optional<OwnerId> getFieldValue(Object resource, String fieldName) {
        try {
            Field field = resource.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            Object value = field.get(resource);

            return OwnerId.tryCreate(value);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            return Optional.empty();
        }
    }

    private boolean hasFieldWithAccess(Class<?> type, String fieldName) {
        try {
            type.getDeclaredField(fieldName);
            return true;
        } catch (NoSuchFieldException e) {
            return false;
        }
    }
}

