package io.github.madamanu.ownable.example.repository;

import io.github.madamanu.ownable.core.resource.ResourceResolver;
import io.github.madamanu.ownable.example.model.BlogPost;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/**
 * Optional custom ResourceResolver example for BlogPost.
 *
 * Active only in the "custom" profile so the default example demonstrates
 * pure resolver autodetection from Spring Data repositories.
 */
@Component
@Profile("custom")
public class BlogPostResolver implements ResourceResolver<BlogPost> {

    private final BlogPostRepository repository;

    public BlogPostResolver(BlogPostRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<BlogPost> findById(Object id) {
        if (id instanceof UUID uuid) {
            return repository.findById(uuid);
        }
        if (id instanceof String str) {
            try {
                return repository.findById(UUID.fromString(str));
            } catch (IllegalArgumentException e) {
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    @Override
    public Class<BlogPost> getResourceType() {
        return BlogPost.class;
    }
}

