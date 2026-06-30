package io.github.madamanu.ownable.spring.security;

import io.github.madamanu.ownable.core.owner.SubjectContext;

import java.util.Optional;

/**
 * Maps a Spring Security principal to an {@link SubjectContext}.
 *
 * @param <T> the supported principal type
 */
public interface PrincipalOwnershipResolver<T> {

    /**
     * @return the principal type supported by this resolver
     */
    Class<T> getPrincipalType();

    /**
     * Resolve an ownership context from the principal.
     *
     * @param principal the authenticated principal
     * @return an ownership context if the principal can be mapped
     */
    Optional<SubjectContext> resolve(T principal);

    /**
     * Check whether this resolver supports the runtime principal instance.
     */
    default boolean supports(Object principal) {
        return principal != null && getPrincipalType().isInstance(principal);
    }

    /**
     * Resolve a runtime principal without exposing unchecked casts to callers.
     */
    default Optional<SubjectContext> resolveFrom(Object principal) {
        if (!supports(principal)) {
            return Optional.empty();
        }

        return resolve(getPrincipalType().cast(principal));
    }
}
