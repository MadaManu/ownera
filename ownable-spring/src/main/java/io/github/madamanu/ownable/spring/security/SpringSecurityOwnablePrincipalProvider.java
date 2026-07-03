package io.github.madamanu.ownable.spring.security;

import io.github.madamanu.ownable.core.exception.ErrorCodes;
import io.github.madamanu.ownable.core.exception.OwnableFailedToConfigureException;
import io.github.madamanu.ownable.core.owner.SubjectContext;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

/**
 * Resolves the current authenticated principal from Spring Security's
 * SecurityContextHolder into an {@link SubjectContext}.
 */
public class SpringSecurityOwnablePrincipalProvider implements OwnershipContextProvider {

    private final List<PrincipalOwnershipResolver<?>> principalResolvers;

    public SpringSecurityOwnablePrincipalProvider(List<PrincipalOwnershipResolver<?>> principalResolvers) {
        this.principalResolvers = List.copyOf(principalResolvers);
    }

    /**
     * Get the current authenticated principal from SecurityContextHolder.
     *
     * @return Optional containing the principal, or empty if not authenticated
     */
    public Optional<Object> getCurrentPrincipalObject() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || !auth.isAuthenticated()) {
            return Optional.empty();
        }

        return Optional.ofNullable(auth.getPrincipal());
    }

    /**
     * Resolve the current authenticated principal to a specific type.
     */
    public <T> Optional<T> getCurrentPrincipal(Class<T> principalType) {
        return getCurrentPrincipalObject()
                .filter(principalType::isInstance)
                .map(principalType::cast);
    }

    /**
     * Resolve the ownership context for the current authenticated principal.
     *
     * @return optional ownership context
     */
    public Optional<SubjectContext> findCurrentOwnershipContext() {
        return getCurrentPrincipalObject()
                .flatMap(principal -> principalResolvers.stream()
                        .map(resolver -> resolver.resolveFrom(principal))
                        .flatMap(Optional::stream)
                        .findFirst());
    }


    @Override
    public SubjectContext resolveCurrentOwnershipContext() {
        return findCurrentOwnershipContext()
                .orElseThrow(() -> new OwnableFailedToConfigureException(
                        ErrorCodes.OWNERSHIP_CONTEXT_NOT_RESOLVED,
                        "No OwnershipContext could be resolved from SecurityContext. " +
                        "Register a PrincipalOwnershipResolver for your Spring Security principal type."
                ));
    }
}

