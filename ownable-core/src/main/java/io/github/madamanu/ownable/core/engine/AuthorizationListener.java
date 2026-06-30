package io.github.madamanu.ownable.core.engine;

/**
 * Observer of authorization outcomes.
 *
 * <p>Unlike an {@link AuthorizationStep}, a listener does <strong>not</strong>
 * participate in the decision and cannot short-circuit the pipeline. Instead the
 * engine notifies listeners about the resolved outcome:
 * <ul>
 *   <li>{@link #onDecision} fires for <strong>every</strong> resolved decision -
 *       allow and deny alike - whenever {@code check(...)} resolves.
 *       This is the canonical hook for audit logging, metrics and caching.</li>
 * </ul>
 *
 * <p>Because deny is a first-class {@link AuthorizationDecision}, observers
 * inspect {@code decision.isDenied()} to react to denials.
 *
 * <p>Listeners must not throw; a misbehaving listener should not be able to alter
 * the authorization result. The engine isolates listener failures.
 */
@FunctionalInterface
public interface AuthorizationListener {

    /**
     * Invoked for every resolved decision (allow or deny).
     *
     * @param context  the authorization context as it stood when the decision was made
     * @param decision the resolved decision
     */
    void onDecision(AuthorizationContext context, AuthorizationDecision decision);
}

