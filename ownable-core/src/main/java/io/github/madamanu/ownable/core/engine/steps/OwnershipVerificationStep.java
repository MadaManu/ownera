package io.github.madamanu.ownable.core.engine.steps;

import io.github.madamanu.ownable.annotation.Ownable;
import io.github.madamanu.ownable.core.engine.AuthorizationContext;
import io.github.madamanu.ownable.core.engine.AuthorizationStep;
import io.github.madamanu.ownable.core.engine.AuthorizationDecision;
import io.github.madamanu.ownable.core.exception.ErrorCodes;
import io.github.madamanu.ownable.core.exception.OwnableInvalidPipelineStateException;
import io.github.madamanu.ownable.core.owner.SubjectContext;

import java.util.Arrays;

/**
 * Core authorization step.
 * Allows access only when the current user owns the resource and the requested
 * action is allowed for owners by the resource-level @Ownable ACL.
 * 
 * This step:
 * 1. Requires that currentSubject is set in the context (by previous step)
 * 2. Compares the current user's ID with the resource owner's ID
 * 3. Applies owner action ACL from @Ownable (if present)
 * 4. Records an ALLOWED decision on a match, or a DENIED decision on a mismatch
 *
 * Missing context populated by earlier steps is treated as an internal error
 * (OwnableInvalidPipelineStateException), not an authorization denial.
 */
public class OwnershipVerificationStep implements AuthorizationStep {

    @Override
    public void execute(AuthorizationContext context) {
        SubjectContext owner = safelyRetrieveOwner(context);

        var resourceOwnerId = context.getResourceOwnerId();

        if (resourceOwnerId == null) {
            throw new OwnableInvalidPipelineStateException(
                    ErrorCodes.RESOURCE_OWNER_ID_NOT_RESOLVED,
                    "Resource owner not resolved before ownership verification"
            );
        }

        boolean userOwnsResource = owner.getSubjectId().equals(resourceOwnerId.getValue());

        if (userOwnsResource && isOwnerActionAllowed(context)) {
            context.setDecision(AuthorizationDecision.allowed(
                    "User " + owner.getSubjectId() + " owns the resource"
            ));
        } else if (userOwnsResource) {
            context.setDecision(AuthorizationDecision.denied(
                    "Owner " + owner.getSubjectId() + " is not allowed to perform action " +
                            context.getAction() + " on " + context.getResourceType().getSimpleName(),
                    context.getLoadedResource(),
                    context.getAction()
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

    private static SubjectContext safelyRetrieveOwner(AuthorizationContext context) {
        SubjectContext owner = context.getCurrentSubject();

        if (owner == null) {
            throw new OwnableInvalidPipelineStateException(
                    ErrorCodes.CURRENT_SUBJECT_NOT_PROVIDED,
                    "Current subject not provided in context"
            );
        }

        return owner;
    }

    @Override
    public String getName() {
        return "OwnershipVerification";
    }

    private boolean isOwnerActionAllowed(AuthorizationContext context) {
        Ownable ownable = context.getResourceType().getAnnotation(Ownable.class);
        if (ownable == null) {
            return true;
        }

        String action = context.getAction();
        return Arrays.stream(ownable.ownerActions())
                .map(String::trim)
                .anyMatch(allowedAction -> "*".equals(allowedAction) || allowedAction.equalsIgnoreCase(action));
    }
}

