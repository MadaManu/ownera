package io.github.madamanu.ownable.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a field as containing the owner ID of a resource.
 * Used together with @Ownable to explicitly identify the owner property,
 * avoiding the need for auto-detection.
 * 
 * Usage:
 * {@code
 * @Ownable
 * public class Car {
 *     @Owner
 *     private String ownerId;
 * }
 * }
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface Owner {
}

