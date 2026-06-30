package io.github.madamanu.ownable.core.engine;

/**
 * Extension point for the authorization pipeline.
 * Each step is responsible for one aspect of authorization verification.
 * 
 * Steps are executed sequentially and can:
 * - Populate the context with data
 * - Short-circuit by recording a decision (allow or deny) via context.setDecision
 * - Signal an internal/programming error by throwing (e.g. IllegalStateException)
 * 
 * Normal authorization failures are NOT exceptions: a step records a denied
 * AuthorizationDecision, which halts the pipeline. Exceptions are reserved for
 * genuine misconfiguration (such as required context missing from a prior step).
 * 
 * Because recording a decision halts the pipeline, a step is NOT a reliable place
 * to observe the final outcome: any step registered after the deciding step will
 * not run. Cross-cutting concerns that must observe the outcome on every path -
 * such as audit logging, metrics and caching - should be implemented as an
 * {@link AuthorizationListener} instead, which the engine always notifies once the
 * pipeline resolves.
 * 
 * This design allows for extensibility without modifying the core engine.
 */
public interface AuthorizationStep {

    /**
     * Execute this step in the authorization pipeline.
     * 
     * @param context the authorization context, populated by previous steps;
     *                record the outcome via {@code context.setDecision(...)} to
     *                allow or deny and halt the pipeline
     */
    void execute(AuthorizationContext context);

    /**
     * Get the name of this step for logging and debugging.
     * 
     * @return the step name
     */
    String getName();
}

