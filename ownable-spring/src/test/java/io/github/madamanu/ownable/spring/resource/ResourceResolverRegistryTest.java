package io.github.madamanu.ownable.spring.resource;

import io.github.madamanu.ownable.core.exception.OwnableFailedToConfigureException;
import io.github.madamanu.ownable.core.resource.ResourceResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for ResourceResolverRegistry.
 */
class ResourceResolverRegistryTest {

    private ResourceResolverRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new ResourceResolverRegistry();
    }

    @Test
    void register_andGetResolver_shouldReturn() {
        ResourceResolver<String> resolver = createMockResolver();
        registry.register(String.class, resolver);

        Optional<ResourceResolver<?>> result = registry.getResolver(String.class);

        assertThat(result).isPresent();
        assertThat(result.get()).isEqualTo(resolver);
    }

    @Test
    void getResolver_withUnregisteredType_shouldReturnEmpty() {
        Optional<ResourceResolver<?>> result = registry.getResolver(Integer.class);

        assertThat(result).isEmpty();
    }

    @Test
    void getResolverOrThrow_withUnregisteredType_shouldThrow() {
        assertThatThrownBy(() ->
                registry.getResolverOrThrow(Integer.class)
        ).isInstanceOf(OwnableFailedToConfigureException.class)
                .hasMessageContaining("RESOURCE_RESOLVER_NOT_REGISTERED")
                .hasMessageContaining("No ResourceResolver registered");
    }

    @Test
    void hasResolver_withRegisteredType_shouldReturnTrue() {
        ResourceResolver<String> resolver = createMockResolver();
        registry.register(String.class, resolver);

        boolean result = registry.hasResolver(String.class);

        assertThat(result).isTrue();
    }

    @Test
    void hasResolver_withUnregisteredType_shouldReturnFalse() {
        boolean result = registry.hasResolver(String.class);

        assertThat(result).isFalse();
    }

    @Test
    void clear_shouldRemoveAllResolvers() {
        registry.register(String.class, createMockResolver());
        registry.register(Integer.class, createMockResolver(Integer.class));

        registry.clear();

        assertThat(registry.getAllResolvers()).isEmpty();
    }

    private ResourceResolver<String> createMockResolver() {
        return createMockResolver(String.class);
    }

    private <T> ResourceResolver<T> createMockResolver(Class<T> resourceType) {
        return new ResourceResolver<>() {
            @Override
            public Optional<T> findById(Object id) {
                return Optional.empty();
            }

            @Override
            public Class<T> getResourceType() {
                return resourceType;
            }
        };
    }
}

