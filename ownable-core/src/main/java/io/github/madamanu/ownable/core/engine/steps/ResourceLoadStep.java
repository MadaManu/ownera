package io.github.madamanu.ownable.core.engine.steps;

import io.github.madamanu.ownable.core.engine.AuthorizationContext;
import io.github.madamanu.ownable.core.engine.AuthorizationStep;
import io.github.madamanu.ownable.core.engine.AuthorizationDecision;
import io.github.madamanu.ownable.core.resource.ResourceResolver;

import java.util.Objects;

/**
 * First step in the authorization pipeline.
 * Loads the resource that will be checked for ownership.
 * 
 * Records a DENIED decision if the resource cannot be found, halting the pipeline.
 */
public class ResourceLoadStep implements AuthorizationStep {

    private final ResourceResolver<?> resourceResolver;

    public ResourceLoadStep(ResourceResolver<?> resourceResolver) {
        this.resourceResolver = Objects.requireNonNull(resourceResolver, "resourceResolver cannot be null");
    }

    @Override
    public void execute(AuthorizationContext context) {

        var maybeResource = resourceResolver.findById(context.getResourceId());

        if (maybeResource.isEmpty()) {
            context.setDecision(AuthorizationDecision.denied(
                    "Resource not found: " + context.getResourceType().getSimpleName() +
                            " with id " + context.getResourceId(),
                    null,
                    context.getAction()
            ));
            return;
        }

        context.setLoadedResource(maybeResource.get());
    }

    @Override
    public String getName() {
        return "ResourceLoad";
    }
}

