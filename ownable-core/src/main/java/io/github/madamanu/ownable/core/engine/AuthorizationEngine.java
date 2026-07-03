package io.github.madamanu.ownable.core.engine;

import io.github.madamanu.ownable.core.owner.SubjectContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Core authorization engine that orchestrates the resource-instance authorization pipeline.
 * 
 * <p><b>Purpose:</b> This engine verifies whether a subject can perform a specific action
 * on an existing resource instance, based on ownership and fine-grained ACLs. It does NOT
 * handle coarse-grained access control (e.g., "can you create any BlogPost?"). That responsibility
 * belongs to Spring Security at the endpoint/method level via @PreAuthorize annotations.</p>
 * 
 * <p><b>Contract with Spring Security:</b>
 * - Spring Security gates: "Who are you? What roles do you have? Can you access this endpoint?"
 * - Ownable engine gates: "Given endpoint access, can you interact with THIS specific resource?"
 * </p>
 * 
 * <p>The pipeline is designed for extensibility:
 * - Each step can be replaced or extended
 * - New steps can be added
 * - Steps can be reordered
 * 
 * Pipeline flow:
 * 1. ResourceLoadStep - loads the resource from the resolver
 * 2. OwnerResolutionStep - extracts owner ID from resource
 * 3. OwnerACLVerificationStep - verifies current user owns resource and action is allowed by owner-level ACL
 *
 * <p>Use {@link #check} to obtain the decision without forcing exceptions.
 * Every check resolves to an {@link AuthorizationDecision} (allow or deny).
 *
 */
public class AuthorizationEngine {

    private final List<AuthorizationStep> steps = new ArrayList<>();
    private final List<AuthorizationListener> listeners = new ArrayList<>();

    public AuthorizationEngine() {
    }

    /**
     * Register a listener that observes the outcome of every authorization check.
     *
     * <p>Listeners are notified after the pipeline resolves, on every outcome path
     * (allowed, denied, and default-deny exception). They cannot alter the decision.
     * This is the intended extension point for audit logging, metrics, and caching.
     *
     * @param listener the listener to register
     * @return this engine for fluent configuration
     */
    public AuthorizationEngine addListener(AuthorizationListener listener) {
        listeners.add(Objects.requireNonNull(listener, "listener cannot be null"));
        return this;
    }

    /**
     * Get all registered listeners.
     *
     * @return immutable copy of the listeners
     */
    public List<AuthorizationListener> getListeners() {
        return new ArrayList<>(listeners);
    }

    /**
     * Add an authorization step to the pipeline.
     *
     * @param step the step to add
     * @return this engine for fluent configuration
     */
    public AuthorizationEngine addStep(AuthorizationStep step) {
        steps.add(Objects.requireNonNull(step, "step cannot be null"));
        return this;
    }

    /**
     * Add authorization steps to the pipeline.
     *
     * @param newSteps the steps to add
     * @return this engine for fluent configuration
     */
    public AuthorizationEngine addSteps(List<AuthorizationStep> newSteps) {
        newSteps.forEach(this::addStep);
        return this;
    }

    /**
     * Get all steps in the pipeline.
     *
     * @return immutable copy of the steps
     */
    public List<AuthorizationStep> getSteps() {
        return new ArrayList<>(steps);
    }

    /**
     * Clear all steps (useful for testing).
     */
    public void clearSteps() {
        steps.clear();
    }

    /**
     * Execute an authorization check and return the decision without throwing.
     *
     * <p>Both outcomes - allow and deny - are returned as an
     * {@link AuthorizationDecision}. Registered listeners are notified via
     * {@code onDecision} on every outcome.
     *
     * @param action the action being performed (e.g., "READ", "UPDATE")
     * @param resourceType the type of resource being accessed
     * @param resourceId the ID of the resource
     * @param currentAuthenticatedUser the currently authenticated user
     * @return the resolved AuthorizationDecision (never null)
     */
    public AuthorizationDecision check(
            String action,
            Class<?> resourceType,
            Object resourceId,
            SubjectContext currentAuthenticatedUser
    ) {
        AuthorizationContext context = runPipeline(action, resourceType, resourceId, currentAuthenticatedUser);
        AuthorizationDecision decision = context.getDecision();
        notifyDecision(context, decision);
        return decision;
    }


    /**
     * Run the step pipeline and guarantee a non-null decision on the context.
     * Steps record their outcome via {@code context.setDecision(...)}; a missing
     * decision is treated as a default deny.
     */
    private AuthorizationContext runPipeline(
            String action,
            Class<?> resourceType,
            Object resourceId,
            SubjectContext currentAuthenticatedUser
    ) {
        Objects.requireNonNull(action, "action cannot be null");
        Objects.requireNonNull(resourceType, "resourceType cannot be null");
        Objects.requireNonNull(resourceId, "resourceId cannot be null");
        Objects.requireNonNull(currentAuthenticatedUser, "currentAuthenticatedUser cannot be null");

        AuthorizationContext context = new AuthorizationContext(action, resourceType, resourceId);
        context.setCurrentSubject(currentAuthenticatedUser);

        // Execute pipeline; a step short-circuits by recording a decision.
        for (AuthorizationStep step : steps) {
            step.execute(context);
            if (context.getDecision() != null) {
                break;
            }
        }

        if (context.getDecision() == null) {
            // If no step recorded a decision, deny by default.
            context.setDecision(AuthorizationDecision.denied("No authorization decision was made"));
        }

        return context;
    }

    private void notifyDecision(AuthorizationContext context, AuthorizationDecision decision) {
        for (AuthorizationListener listener : listeners) {
            try {
                listener.onDecision(context, decision);
            } catch (RuntimeException ignored) {
                // A misbehaving listener must never affect the authorization outcome.
            }
        }
    }
}

