package io.github.madamanu.ownable.core.engine.steps;

import io.github.madamanu.ownable.core.engine.AuthorizationContext;
import io.github.madamanu.ownable.core.engine.AuthorizationStep;
import io.github.madamanu.ownable.core.engine.AuthorizationDecision;
import io.github.madamanu.ownable.core.owner.SubjectContext;

/**
 * Core authorization step for the MVP.
 * Implements the single rule: the user may access the resource if they own it.
 * 
 * This step:
 * 1. Requires that currentSubject is set in the context (by previous step)
 * 2. Compares the current user's ID with the resource owner's ID
 * 3. Records an ALLOWED decision on a match, or a DENIED decision on a mismatch
 *
 * Missing context populated by earlier steps is treated as an internal error
 * (IllegalStateException), not an authorization denial.
 */
public class OwnershipVerificationStep implements AuthorizationStep {

    @Override
    public void execute(AuthorizationContext context) {
        SubjectContext owner = context.getCurrentSubject();
        
        if (owner == null) {
            throw new IllegalStateException(
                    "Current subject not provided in context"
            );
        }

        var resourceOwnerId = context.getResourceOwnerId();
        
        if (resourceOwnerId == null) {
            throw new IllegalStateException(
                    "Resource owner not resolved before ownership verification"
            );
        }

        // MVP Rule: User may access if they own it
        if (owner.getSubjectId().equals(resourceOwnerId.getValue())) {
            context.setDecision(AuthorizationDecision.allowed(
                    "User " + owner.getSubjectId() + " owns the resource"
            ));
        } else {
            context.setDecision(AuthorizationDecision.denied(
                    "User " + owner.getSubjectId() + " does not own this " +
                            context.getResourceType().getSimpleName(),
                    context.getLoadedResource(),
                    context.getAction()
            ));
        }
    }

    @Override
    public String getName() {
        return "OwnershipVerification";
    }
}

