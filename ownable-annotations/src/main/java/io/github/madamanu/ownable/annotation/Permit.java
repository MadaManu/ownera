package io.github.madamanu.ownable.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a method as requiring ownership authorization.
 * The framework will automatically:
 * 1. Resolve the resource from method parameters
 * 2. Load the resource using the appropriate ResourceResolver
 * 3. Extract the owner ID from the resource
 * 4. Verify that the current authenticated user owns the resource
 * 5. Deny access (HTTP 403) if authorization fails
 * 
 * Usage:
 * {@code
 * @GetMapping("/cars/{id}")
 * @Permit(action = "READ", resource = Car.class)
 * public CarDto get(@PathVariable UUID id) {
 *     // authorization is automatic
 *     ...
 * }
 * }
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Permit {

    /**
     * The action being performed on the resource.
     * In the MVP, all actions are treated the same (ownership-based).
     * Future versions will differentiate by action.
     * 
     * @return the action type
     */
    String action() default "READ";

    /**
     * The resource class being protected.
     * This is used to locate the appropriate ResourceResolver.
     * 
     * @return the resource class
     */
    Class<?> resource();

    /**
     * Optional: The name of the method parameter containing the resource ID.
     * If not specified, the framework will auto-detect from path variables
     * or request parameters based on resource type.
     * 
     * @return the parameter name, or empty string for auto-detection
     */
    String param() default "";
}

