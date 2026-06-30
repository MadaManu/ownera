package io.github.madamanu.ownable.spring.security;

import io.github.madamanu.ownable.core.owner.SubjectContext;

/**
 * Resolves the current authenticated owner into an {@link SubjectContext}.
 */
public interface OwnershipContextProvider {

    /**
     * Resolve the current authenticated owner.
     *
     * @return the current ownership context
     * @throws IllegalStateException if no authenticated owner can be resolved
     */
    SubjectContext resolveCurrentOwnershipContext();
}
