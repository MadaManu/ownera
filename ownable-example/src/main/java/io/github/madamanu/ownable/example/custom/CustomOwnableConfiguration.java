package io.github.madamanu.ownable.example.custom;

import io.github.madamanu.ownable.core.owner.OwnerResolver;
import io.github.madamanu.ownable.core.owner.ReflectionOwnerResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Optional custom Ownable configuration example.
 *
 * Enabled with the "custom" Spring profile to showcase how applications can
 * override default Ownable beans while still using @Permit in controllers.
 */
@Configuration
@Profile("custom")
public class CustomOwnableConfiguration {

    @Bean
    public OwnerResolver customOwnerResolver() {
        // Explicitly configure owner property lookup instead of relying on auto-detection.
        return new ReflectionOwnerResolver("ownerId");
    }
}

