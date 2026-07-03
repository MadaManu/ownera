package io.github.madamanu.ownable.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a class as an ownable resource.
 * This annotation helps the framework identify resources and can optionally
 * specify the name of the owner property.
 * 
 * Usage:
 * {@code
 * @Ownable
 * public class Car {
 *     @Owner
 *     private String ownerId;
 * }
 * }
 * 
 * or
 * 
 * {@code
 * @Ownable(owner = "ownerId", ownerActions = {"READ", "UPDATE"})
 * public class Car {
 *     private String ownerId;
 * }
 * }
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Ownable {

    /**
     * Optional: The name of the property that contains the owner ID.
     * If not specified, the framework will auto-detect using common patterns.
     * 
     * @return the owner property name, or empty string for auto-detection
     */
    String owner() default "";

    /**
     * Allowed actions for the resource owner.
     *
     * <p>Examples: "READ", "UPDATE", "DELETE". Use "*" to allow all actions.
     * Matching is case-insensitive.
     *
     * <p>Default keeps backward-compatible behavior where owners are allowed for
     * all actions.
     *
     * @return owner-allowed action names
     */
    String[] ownerActions() default {"*"};
}

