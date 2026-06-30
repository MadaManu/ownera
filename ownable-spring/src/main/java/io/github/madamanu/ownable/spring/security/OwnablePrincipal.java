package io.github.madamanu.ownable.spring.security;

/**
 * Interface that authenticated principals must implement to work with Ownable.
 * This bridges Spring Security with the Ownable authorization system.
 * 
 * Example principal:
 * {@code
 * public class AppUser implements OwnablePrincipal {
 *     private String id;
 *     
 *     @Override
 *     public String getId() {
 *         return id;
 *     }
 * }
 * }
 */
public interface OwnablePrincipal {

    /**
     * Get the unique identifier of this principal.
     * This will be compared against resource owner IDs for authorization.
     *
     * @return the principal's ID
     */
    String getId();
}

