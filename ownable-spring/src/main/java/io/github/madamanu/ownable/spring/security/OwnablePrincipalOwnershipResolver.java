package io.github.madamanu.ownable.spring.security;

import io.github.madamanu.ownable.core.owner.SubjectContext;

import java.util.Optional;

/**
 * Default resolver for principals that already implement {@link OwnablePrincipal}.
 */
public class OwnablePrincipalOwnershipResolver implements PrincipalOwnershipResolver<OwnablePrincipal> {

    @Override
    public Class<OwnablePrincipal> getPrincipalType() {
        return OwnablePrincipal.class;
    }

    @Override
    public Optional<SubjectContext> resolve(OwnablePrincipal principal) {
        return Optional.of(new SubjectContext(principal.getId()));
    }
}
