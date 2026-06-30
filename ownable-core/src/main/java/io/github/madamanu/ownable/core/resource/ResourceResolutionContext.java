package io.github.madamanu.ownable.core.resource;

import java.util.Objects;

/**
 * Context for resource resolution, containing the resource ID
 * and the resource type to be loaded.
 */
public class ResourceResolutionContext {

    private final Object resourceId;
    private final Class<?> resourceType;

    public ResourceResolutionContext(Object resourceId, Class<?> resourceType) {
        this.resourceId = Objects.requireNonNull(resourceId, "resourceId cannot be null");
        this.resourceType = Objects.requireNonNull(resourceType, "resourceType cannot be null");
    }

    public Object getResourceId() {
        return resourceId;
    }

    public Class<?> getResourceType() {
        return resourceType;
    }

    @Override
    public String toString() {
        return "ResourceResolutionContext{" +
                "resourceId=" + resourceId +
                ", resourceType=" + resourceType +
                '}';
    }
}

