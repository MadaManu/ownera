package io.github.madamanu.ownable.spring.autoconfigure;

import io.github.madamanu.ownable.core.resource.ResourceResolver;
import io.github.madamanu.ownable.spring.resource.ResourceResolverRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.data.annotation.Id;
import org.springframework.data.repository.CrudRepository;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OwnableAutoConfigurationTest {

    private final OwnableAutoConfiguration configuration = new OwnableAutoConfiguration();

    @Test
    void resourceResolverRegistry_withCrudRepository_shouldAutoRegisterResolver() {
        UuidResourceRepository repository = mock(UuidResourceRepository.class);
        UUID id = UUID.randomUUID();
        UuidResource resource = new UuidResource();
        when(repository.findById(any())).thenReturn(Optional.of(resource));

        ResourceResolverRegistry registry = configuration.resourceResolverRegistry(
                Map.of(),
                Map.of("uuidRepository", repository)
        );

        ResourceResolver<?> resolver = registry.getResolverOrThrow(UuidResource.class);
        Optional<?> loaded = resolver.findById(id.toString());

        assertThat(loaded).isPresent();
        assertThat(loaded.orElseThrow()).isSameAs(resource);
        verify(repository).findById(id);
    }

    @Test
    void resourceResolverRegistry_withExplicitResolver_shouldNotOverrideIt() {
        UuidResourceRepository repository = mock(UuidResourceRepository.class);
        ResourceResolver<UuidResource> explicitResolver = new ResourceResolver<>() {
            @Override
            public Optional<UuidResource> findById(Object id) {
                return Optional.empty();
            }

            @Override
            public Class<UuidResource> getResourceType() {
                return UuidResource.class;
            }
        };

        ResourceResolverRegistry registry = configuration.resourceResolverRegistry(
                Map.of("explicit", explicitResolver),
                Map.of("uuidRepository", repository)
        );

        assertThat(registry.getResolverOrThrow(UuidResource.class)).isSameAs(explicitResolver);
    }

    interface UuidResourceRepository extends CrudRepository<UuidResource, Object> {
    }

    static class UuidResource {
        @Id
        private UUID id;
    }
}

