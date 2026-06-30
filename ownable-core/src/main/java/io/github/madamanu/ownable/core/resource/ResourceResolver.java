package io.github.madamanu.ownable.core.resource;

import java.util.Optional;

/**
 * Strategy for loading a resource by its ID.
 * Implementations are responsible for retrieving resources from database,
 * cache, or other persistent storage.
 * 
 * Generic design allows different resolvers for different resource types.
 * Spring integration will automatically discover and wire ResourceResolver
 * implementations using type parameters.
 * 
 * @param <T> the resource type this resolver handles
 */
public interface ResourceResolver<T> {

    /**
     * Load a resource by its ID.
     *
     * @param id the resource identifier
     * @return Optional containing the resource, or empty if not found
     */
    Optional<T> findById(Object id);

    /**
     * Get the resource type this resolver handles.
     *
     * @return the resource class
     */
    Class<T> getResourceType();
}

