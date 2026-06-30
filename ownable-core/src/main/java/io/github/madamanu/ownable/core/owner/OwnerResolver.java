package io.github.madamanu.ownable.core.owner;

import java.util.Optional;

/**
 * Strategy for resolving the owner of a resource.
 * Implementations extract owner ID from a resource using various mechanisms
 * (reflection, custom logic, strategy patterns, etc.).
 * 
 * This interface is designed to be extended for complex ownership models
 * in future versions (e.g., group ownership, delegated ownership).
 */
public interface OwnerResolver {

    /**
     * Resolve the owner ID from the given resource.
     *
     * @param resource the resource to extract ownership from
     * @return Optional containing the owner ID, or empty if resource is not owned
     */
    Optional<OwnerId> resolveOwner(Object resource);

    /**
     * Check if this resolver can handle the given resource type.
     *
     * @param resourceType the resource class
     * @return true if this resolver can resolve ownership, false otherwise
     */
    boolean canResolve(Class<?> resourceType);
}

