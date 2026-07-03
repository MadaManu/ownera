package io.github.madamanu.ownable.spring.resource;

import io.github.madamanu.ownable.core.exception.ErrorCodes;
import io.github.madamanu.ownable.core.exception.OwnableFailedToConfigureException;
import io.github.madamanu.ownable.core.resource.ResourceResolver;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Registry of ResourceResolvers indexed by resource type.
 * Allows the authorization engine to locate the correct resolver
 * for any given resource type.
 * 
 * In Spring integration, this is populated automatically by scanning
 * for ResourceResolver beans.
 */
public class ResourceResolverRegistry {

    private final Map<Class<?>, ResourceResolver<?>> resolvers = new HashMap<>();

    /**
     * Register a resolver for a resource type.
     *
     * @param resourceType the type the resolver handles
     * @param resolver the resolver instance
     * @param <T> the resource type
     */
    public <T> void register(Class<T> resourceType, ResourceResolver<T> resolver) {
        resolvers.put(resourceType, resolver);
    }

    /**
     * Get a resolver for a resource type.
     *
     * @param resourceType the resource type
     * @return Optional containing the resolver, or empty if not registered
     */
    public Optional<ResourceResolver<?>> getResolver(Class<?> resourceType) {
        return Optional.ofNullable(resolvers.get(resourceType));
    }

    /**
     * Get a resolver, throwing if not found.
     *
     * @param resourceType the resource type
     * @return the resolver
     * @throws OwnableFailedToConfigureException if resolver not registered
     */
    public ResourceResolver<?> getResolverOrThrow(Class<?> resourceType) {
        return getResolver(resourceType)
                .orElseThrow(() -> new OwnableFailedToConfigureException(
                        ErrorCodes.RESOURCE_RESOLVER_NOT_REGISTERED,
                        "No ResourceResolver registered for type: " + resourceType.getName()
                ));
    }

    /**
     * Get all registered resolvers.
     *
     * @return copy of the resolver map
     */
    public Map<Class<?>, ResourceResolver<?>> getAllResolvers() {
        return new HashMap<>(resolvers);
    }

    /**
     * Clear all registered resolvers (useful for testing).
     */
    public void clear() {
        resolvers.clear();
    }

    /**
     * Check if a resolver is registered for a type.
     *
     * @param resourceType the resource type
     * @return true if registered
     */
    public boolean hasResolver(Class<?> resourceType) {
        return resolvers.containsKey(resourceType);
    }
}

