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
  * Core authorization step for verifying owner-based ACL access.
  * 
  * <p>Verifies whether the current subject is authorized to perform an action on an existing resource,
  * based on ownership and the resource type's owner-level ACL configuration ({@code @Ownable(ownerActions = {...})}).</p>
  * 
  * <p><b>What this step does:</b></p>
  * <ol>
  *   <li>Checks that currentSubject is set in the context (by previous steps)</li>
  *   <li>Checks that resourceOwnerId is resolved (by previous steps)</li>
  *   <li>Verifies the current user's ID matches the resource owner's ID</li>
  *   <li>Applies the resource type's ownerActions as an ACL ceiling</li>
  *   <li>Records ALLOWED if both ownership and action ACL pass, DENIED otherwise</li>
  * </ol>
  *
  * <p><b>Semantic meaning:</b> "Is the current user the owner of this resource AND is this action allowed by their owner-level ACL?"</p>
  *
  * <p><b>Note:</b> This step is only for resource-instance authorization. For CREATE operations,
  * use Spring Security @PreAuthorize at the endpoint level (e.g., @PreAuthorize("isAuthenticated()")
  * or @PreAuthorize("hasRole('ADMIN')")). CREATE is not managed by this pipeline.</p>
  *
  * <p>Missing context populated by earlier steps is treated as an internal error
  * (OwnableInvalidPipelineStateException), not an authorization denial.</p>
  */
public class OwnerACLVerificationStep implements AuthorizationStep {

    @Override
    public void execute(AuthorizationContext context) {
        SubjectContext subject = safelyRetrieveSubject(context);

        var resourceOwnerId = context.getResourceOwnerId();

        if (resourceOwnerId == null) {
            throw new OwnableInvalidPipelineStateException(
                    ErrorCodes.RESOURCE_OWNER_ID_NOT_RESOLVED,
                    "Resource owner not resolved before ACL verification"
            );
        }

        boolean userOwnsResource = subject.getSubjectId().equals(resourceOwnerId.getValue());

        if (userOwnsResource && isActionAllowedByOwnerACL(context)) {
            context.setDecision(AuthorizationDecision.allowed(
                    "User " + subject.getSubjectId() + " owns the resource and action is allowed"
            ));
        } else if (userOwnsResource) {
            context.setDecision(AuthorizationDecision.denied(
                    "Owner " + subject.getSubjectId() + " is not allowed to perform action " +
                            context.getAction() + " on " + context.getResourceType().getSimpleName(),
                    context.getLoadedResource(),
                    context.getAction()
            ));
        } else {
            context.setDecision(AuthorizationDecision.denied(
                    "User " + subject.getSubjectId() + " does not own this " +
                            context.getResourceType().getSimpleName(),
                    context.getLoadedResource(),
                    context.getAction()
            ));
        }
    }

    private static SubjectContext safelyRetrieveSubject(AuthorizationContext context) {
        SubjectContext subject = context.getCurrentSubject();

        if (subject == null) {
            throw new OwnableInvalidPipelineStateException(
                    ErrorCodes.CURRENT_SUBJECT_NOT_PROVIDED,
                    "Current subject not provided in context"
            );
        }

        return subject;
    }

    @Override
    public String getName() {
        return "OwnerACLVerification";
    }

    /**
     * Check if the action is allowed in the resource's owner-level ACL.
     * 
     * @param context the authorization context containing the resource type and action
     * @return true if the action is allowed, false otherwise
     */
    private boolean isActionAllowedByOwnerACL(AuthorizationContext context) {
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

