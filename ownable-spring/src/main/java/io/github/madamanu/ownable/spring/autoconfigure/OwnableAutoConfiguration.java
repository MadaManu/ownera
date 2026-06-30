package io.github.madamanu.ownable.spring.autoconfigure;

import io.github.madamanu.ownable.core.engine.AuthorizationEngine;
import io.github.madamanu.ownable.core.engine.steps.OwnerResolutionStep;
import io.github.madamanu.ownable.core.engine.steps.OwnershipVerificationStep;
import io.github.madamanu.ownable.core.owner.OwnerResolver;
import io.github.madamanu.ownable.core.owner.ReflectionOwnerResolver;
import io.github.madamanu.ownable.core.resource.ResourceResolver;
import io.github.madamanu.ownable.spring.aop.OwnableAdvisorFactory;
import io.github.madamanu.ownable.spring.aop.OwnableMethodInterceptor;
import io.github.madamanu.ownable.spring.resource.RepositoryBackedResourceResolver;
import io.github.madamanu.ownable.spring.resource.ResourceResolverRegistry;
import io.github.madamanu.ownable.spring.security.OwnablePrincipalOwnershipResolver;
import io.github.madamanu.ownable.spring.security.OwnershipContextProvider;
import io.github.madamanu.ownable.spring.security.PrincipalOwnershipResolver;
import io.github.madamanu.ownable.spring.security.SpringSecurityOwnablePrincipalProvider;
import org.springframework.aop.support.AopUtils;
import org.springframework.aop.Advisor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.ResolvableType;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.Map;

/**
 * Spring Boot auto-configuration for Ownable.
 * 
 * Automatically creates and wires all necessary beans when:
 * 1. Spring Security is on the classpath
 * 2. Spring AOP is available
 * 3. ownable.enabled property is not false (default: true)
 * 
 * This allows developers to simply add the dependency and start using @Permit
 * without any manual bean registration.
 */
@Configuration
@ConditionalOnClass(org.springframework.security.core.Authentication.class)
@ConditionalOnProperty(
        name = "ownable.enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class OwnableAutoConfiguration {

    /**
     * Auto-register all ResourceResolver beans by scanning the application context.
     */
    @Bean
    @ConditionalOnMissingBean
    public ResourceResolverRegistry resourceResolverRegistry(
            Map<String, ResourceResolver<?>> resolverBeans,
            Map<String, CrudRepository<?, ?>> repositoryBeans
    ) {
        ResourceResolverRegistry registry = new ResourceResolverRegistry();

        // Explicit ResourceResolver beans always take precedence.
        for (ResourceResolver<?> resolver : resolverBeans.values()) {
            ResolvableType type = ResolvableType.forClass(resolver.getClass())
                    .as(ResourceResolver.class);

            Class<?> resourceType = type.getGeneric(0).resolve();

            if (resourceType != null) {
                registerResolver(registry, resourceType, resolver);
            }
        }

        // Auto-create resolvers from Spring Data repositories if none exists.
        for (CrudRepository<?, ?> repository : repositoryBeans.values()) {
            registerRepositoryResolver(registry, repository);
        }

        return registry;
    }

    private void registerRepositoryResolver(
            ResourceResolverRegistry registry,
            CrudRepository<?, ?> repository
    ) {
        ResolvableType repositoryType = ResolvableType.forInstance(repository).as(CrudRepository.class);

        if (repositoryType.resolve() == null) {
            repositoryType = ResolvableType.forClass(AopUtils.getTargetClass(repository)).as(CrudRepository.class);
        }

        Class<?> resourceType = repositoryType.getGeneric(0).resolve();
        Class<?> idType = repositoryType.getGeneric(1).resolve();

        if (resourceType == null || idType == null || registry.hasResolver(resourceType)) {
            return;
        }

        RepositoryBackedResourceResolver<?> resolver =
                new RepositoryBackedResourceResolver<>(repository, resourceType, idType);
        registerResolver(registry, resourceType, resolver);
    }

    private <T> void registerResolver(
            ResourceResolverRegistry registry,
            Class<?> resourceType,
            ResourceResolver<?> resolver
    ) {
        @SuppressWarnings("unchecked")
        Class<T> typedResourceType = (Class<T>) resourceType;
        @SuppressWarnings("unchecked")
        ResourceResolver<T> typedResolver = (ResourceResolver<T>) resolver;
        registry.register(typedResourceType, typedResolver);
    }

    /**
     * Create the default owner resolver using reflection.
     */
    @Bean
    @ConditionalOnMissingBean
    public OwnerResolver ownerResolver(OwnableProperties properties) {
        String ownerPropertyName = properties.getOwnerPropertyName();
        return ownerPropertyName.isEmpty() ?
                new ReflectionOwnerResolver() :
                new ReflectionOwnerResolver(ownerPropertyName);
    }

    /**
     * Create the authorization engine with all steps configured.
     * Note: ResourceLoadStep is created dynamically during authorization with the correct resolver.
     */
    @Bean
    @ConditionalOnMissingBean
    public AuthorizationEngine authorizationEngine(
            OwnerResolver ownerResolver
    ) {
        AuthorizationEngine engine = new AuthorizationEngine();

        // Note: ResourceLoadStep is added dynamically in OwnableMethodInterceptor
        // since we need the correct resolver based on the resource type being authorized
        engine.addStep(new OwnerResolutionStep(ownerResolver));
        engine.addStep(new OwnershipVerificationStep());

        return engine;
    }

    /**
     * Default principal resolver for users that implement OwnablePrincipal.
     */
    @Bean
    @ConditionalOnMissingBean(OwnablePrincipalOwnershipResolver.class)
    public OwnablePrincipalOwnershipResolver ownablePrincipalOwnershipResolver() {
        return new OwnablePrincipalOwnershipResolver();
    }

    /**
     * Create the ownership context provider used by the interceptor.
     */
    @Bean
    @ConditionalOnMissingBean
    public OwnershipContextProvider ownershipContextProvider(
            List<PrincipalOwnershipResolver<?>> principalOwnershipResolvers
    ) {
        return new SpringSecurityOwnablePrincipalProvider(principalOwnershipResolvers);
    }

    /**
     * Create the method interceptor.
     */
    @Bean
    @ConditionalOnMissingBean
    public OwnableMethodInterceptor ownableMethodInterceptor(
            AuthorizationEngine authorizationEngine,
            ResourceResolverRegistry resourceResolverRegistry,
            OwnershipContextProvider ownershipContextProvider
    ) {
        return new OwnableMethodInterceptor(
                authorizationEngine,
                resourceResolverRegistry,
                ownershipContextProvider
        );
    }

    /**
     * Create the AOP advisor to wire everything together.
     */
    @Bean
    @ConditionalOnMissingBean
    public Advisor ownableAdvisor(OwnableMethodInterceptor interceptor) {
        return OwnableAdvisorFactory.createAdvisor(interceptor);
    }

    /**
     * Configuration properties for Ownable.
     */
    @Bean
    @ConditionalOnMissingBean
    public OwnableProperties ownableProperties() {
        return new OwnableProperties();
    }
}

