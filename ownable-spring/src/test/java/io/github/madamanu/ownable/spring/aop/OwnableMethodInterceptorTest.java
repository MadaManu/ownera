package io.github.madamanu.ownable.spring.aop;

import io.github.madamanu.ownable.annotation.Ownable;
import io.github.madamanu.ownable.annotation.Permit;
import io.github.madamanu.ownable.core.engine.AuthorizationEngine;
import io.github.madamanu.ownable.core.engine.steps.OwnerResolutionStep;
import io.github.madamanu.ownable.core.engine.steps.OwnershipVerificationStep;
import io.github.madamanu.ownable.core.owner.OwnerResolver;
import io.github.madamanu.ownable.core.owner.OwnerId;
import io.github.madamanu.ownable.core.owner.SubjectContext;
import io.github.madamanu.ownable.core.resource.ResourceResolver;
import io.github.madamanu.ownable.spring.resource.ResourceResolverRegistry;
import io.github.madamanu.ownable.spring.security.OwnershipContextProvider;
import io.github.madamanu.ownable.spring.security.OwnablePrincipal;
import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Integration tests for OwnableMethodInterceptor.
 */
class OwnableMethodInterceptorTest {

    @Test
    void intercept_permitAnnotatedMethod_shouldCheckAuthorization() {
        // Setup
        String userId = "alice";
        UUID resourceId = UUID.randomUUID();
        String resource = "test-resource";

        // Create test principal
        OwnablePrincipal principal = mock(OwnablePrincipal.class);
        when(principal.getId()).thenReturn(userId);

        // Setup security context
        Authentication auth = mock(Authentication.class);
        when(auth.isAuthenticated()).thenReturn(true);
        when(auth.getPrincipal()).thenReturn(principal);
        SecurityContextHolder.setContext(new SecurityContextImpl(auth));

        // Create resolvers
        ResourceResolver<String> resourceResolver = new ResourceResolver<String>() {
            @Override
            public Optional<String> findById(Object id) {
                if (id.equals(resourceId)) {
                    return Optional.of(resource);
                }
                return Optional.empty();
            }

            @Override
            public Class<String> getResourceType() {
                return String.class;
            }
        };

        OwnerResolver ownerResolver = new OwnerResolver() {
            @Override
            public Optional<OwnerId> resolveOwner(Object resource) {
                return Optional.of(new OwnerId(userId));
            }

            @Override
            public boolean canResolve(Class<?> resourceType) {
                return true;
            }
        };

        // Setup engine and registry
        AuthorizationEngine engine = new AuthorizationEngine();
        engine.addStep(new OwnerResolutionStep(ownerResolver));
        engine.addStep(new OwnershipVerificationStep());

        ResourceResolverRegistry registry = new ResourceResolverRegistry();
        registry.register(String.class, resourceResolver);

        // Create interceptor
        OwnableMethodInterceptor interceptor = new OwnableMethodInterceptor(engine, registry);

        // Create proxy with interceptor
        TestService target = new TestServiceImpl();
        ProxyFactory factory = new ProxyFactory(target);
        factory.addAdvice(interceptor);
        TestService proxy = (TestService) factory.getProxy();

        // Test: Should allow when user owns resource
        assertThatNoException().isThrownBy(() ->
                proxy.protectedMethod(resourceId)
        );
    }

    @Test
    void intercept_permitAnnotatedMethodWithWrongOwner_shouldThrow() {
        // Setup
        String aliceId = "alice";
        String bobId = "bob";
        UUID resourceId = UUID.randomUUID();
        String resource = "test-resource";

        // Create test principal (Alice)
        OwnablePrincipal principal = mock(OwnablePrincipal.class);
        when(principal.getId()).thenReturn(aliceId);

        // Setup security context
        Authentication auth = mock(Authentication.class);
        when(auth.isAuthenticated()).thenReturn(true);
        when(auth.getPrincipal()).thenReturn(principal);
        SecurityContextHolder.setContext(new SecurityContextImpl(auth));

        // Create resolvers (resource owned by Bob)
        ResourceResolver<String> resourceResolver = new ResourceResolver<String>() {
            @Override
            public Optional<String> findById(Object id) {
                if (id.equals(resourceId)) {
                    return Optional.of(resource);
                }
                return Optional.empty();
            }

            @Override
            public Class<String> getResourceType() {
                return String.class;
            }
        };

        OwnerResolver ownerResolver = new OwnerResolver() {
            @Override
            public Optional<OwnerId> resolveOwner(Object resource) {
                return Optional.of(new OwnerId(bobId));  // Bob owns it
            }

            @Override
            public boolean canResolve(Class<?> resourceType) {
                return true;
            }
        };

        // Setup engine and registry
        AuthorizationEngine engine = new AuthorizationEngine();
        engine.addStep(new OwnerResolutionStep(ownerResolver));
        engine.addStep(new OwnershipVerificationStep());

        ResourceResolverRegistry registry = new ResourceResolverRegistry();
        registry.register(String.class, resourceResolver);

        // Create interceptor
        OwnableMethodInterceptor interceptor = new OwnableMethodInterceptor(engine, registry);

        // Create proxy with interceptor
        TestService target = new TestServiceImpl();
        ProxyFactory factory = new ProxyFactory(target);
        factory.addAdvice(interceptor);
        TestService proxy = (TestService) factory.getProxy();

        // Test: Should deny when user doesn't own resource
        assertThatThrownBy(() ->
                proxy.protectedMethod(resourceId)
        ).isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("does not own");
    }

    @Test
    void intercept_permitAnnotatedMethod_withCustomOwnershipContextProvider_shouldAuthorize() {
        String userId = "alice";
        UUID resourceId = UUID.randomUUID();
        String resource = "test-resource";

        ResourceResolver<String> resourceResolver = new ResourceResolver<String>() {
            @Override
            public Optional<String> findById(Object id) {
                if (id.equals(resourceId)) {
                    return Optional.of(resource);
                }
                return Optional.empty();
            }

            @Override
            public Class<String> getResourceType() {
                return String.class;
            }
        };

        OwnerResolver ownerResolver = new OwnerResolver() {
            @Override
            public Optional<OwnerId> resolveOwner(Object resource) {
                return Optional.of(new OwnerId(userId));
            }

            @Override
            public boolean canResolve(Class<?> resourceType) {
                return true;
            }
        };

        AuthorizationEngine engine = new AuthorizationEngine();
        engine.addStep(new OwnerResolutionStep(ownerResolver));
        engine.addStep(new OwnershipVerificationStep());

        ResourceResolverRegistry registry = new ResourceResolverRegistry();
        registry.register(String.class, resourceResolver);

        OwnershipContextProvider ownershipContextProvider = () -> new SubjectContext(userId, "alice");
        OwnableMethodInterceptor interceptor = new OwnableMethodInterceptor(engine, registry, ownershipContextProvider);

        TestService target = new TestServiceImpl();
        ProxyFactory factory = new ProxyFactory(target);
        factory.addAdvice(interceptor);
        TestService proxy = (TestService) factory.getProxy();

        assertThatNoException().isThrownBy(() -> proxy.protectedMethod(resourceId));
    }

    @Test
    void intercept_whenOwnerActionDeniedByAcl_shouldThrow() {
        String userId = "alice";
        UUID resourceId = UUID.randomUUID();
        ReadOnlyResource resource = new ReadOnlyResource();

        OwnablePrincipal principal = mock(OwnablePrincipal.class);
        when(principal.getId()).thenReturn(userId);

        Authentication auth = mock(Authentication.class);
        when(auth.isAuthenticated()).thenReturn(true);
        when(auth.getPrincipal()).thenReturn(principal);
        SecurityContextHolder.setContext(new SecurityContextImpl(auth));

        ResourceResolver<ReadOnlyResource> resourceResolver = new ResourceResolver<ReadOnlyResource>() {
            @Override
            public Optional<ReadOnlyResource> findById(Object id) {
                if (id.equals(resourceId)) {
                    return Optional.of(resource);
                }
                return Optional.empty();
            }

            @Override
            public Class<ReadOnlyResource> getResourceType() {
                return ReadOnlyResource.class;
            }
        };

        OwnerResolver ownerResolver = new OwnerResolver() {
            @Override
            public Optional<OwnerId> resolveOwner(Object loadedResource) {
                return Optional.of(new OwnerId(userId));
            }

            @Override
            public boolean canResolve(Class<?> resourceType) {
                return true;
            }
        };

        AuthorizationEngine engine = new AuthorizationEngine();
        engine.addStep(new OwnerResolutionStep(ownerResolver));
        engine.addStep(new OwnershipVerificationStep());

        ResourceResolverRegistry registry = new ResourceResolverRegistry();
        registry.register(ReadOnlyResource.class, resourceResolver);

        OwnableMethodInterceptor interceptor = new OwnableMethodInterceptor(engine, registry);

        ReadOnlyService target = new ReadOnlyServiceImpl();
        ProxyFactory factory = new ProxyFactory(target);
        factory.addAdvice(interceptor);
        ReadOnlyService proxy = (ReadOnlyService) factory.getProxy();

        assertThatThrownBy(() -> proxy.delete(resourceId))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("not allowed to perform action DELETE");
    }

    // Test fixtures
    interface TestService {
        String protectedMethod(UUID id);
    }

    static class TestServiceImpl implements TestService {
        @Override
        @Permit(action = "READ", resource = String.class)
        public String protectedMethod(UUID id) {
            return "success";
        }
    }

    interface ReadOnlyService {
        String delete(UUID id);
    }

    static class ReadOnlyServiceImpl implements ReadOnlyService {
        @Override
        @Permit(action = "DELETE", resource = ReadOnlyResource.class)
        public String delete(UUID id) {
            return "success";
        }
    }

    @Ownable(ownerActions = {"READ"})
    static class ReadOnlyResource {
    }
}

