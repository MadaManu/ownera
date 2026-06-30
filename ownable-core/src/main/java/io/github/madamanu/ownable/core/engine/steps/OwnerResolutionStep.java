package io.github.madamanu.ownable.core.engine.steps;

import io.github.madamanu.ownable.core.engine.AuthorizationContext;
import io.github.madamanu.ownable.core.engine.AuthorizationStep;
import io.github.madamanu.ownable.core.engine.AuthorizationDecision;
import io.github.madamanu.ownable.core.owner.OwnerResolver;

import java.util.Objects;

/**
 * Second step in the authorization pipeline.
 * Extracts the owner ID from the loaded resource.
 * 
 * Records a DENIED decision if the resource has no identifiable owner.
 * Throws IllegalStateException for internal pipeline misconfiguration
 * (e.g. the resource was not loaded by a previous step).
 */
public class OwnerResolutionStep implements AuthorizationStep {

    private final OwnerResolver ownerResolver;

    public OwnerResolutionStep(OwnerResolver ownerResolver) {
        this.ownerResolver = Objects.requireNonNull(ownerResolver, "ownerResolver cannot be null");
    }

    @Override
    public void execute(AuthorizationContext context) {
        Object resource = context.getLoadedResource();
        
        if (resource == null) {
            throw new IllegalStateException(
                    "Resource not loaded before owner resolution"
            );
        }

        var maybeOwnerId = ownerResolver.resolveOwner(resource);

        if (maybeOwnerId.isEmpty()) {
            context.setDecision(AuthorizationDecision.denied(
                    "Cannot determine owner of resource: " +
                            context.getResourceType().getSimpleName(),
                    resource,
                    context.getAction()
            ));
            return;
        }

        context.setResourceOwnerId(maybeOwnerId.get());
    }

    @Override
    public String getName() {
        return "OwnerResolution";
    }
}

