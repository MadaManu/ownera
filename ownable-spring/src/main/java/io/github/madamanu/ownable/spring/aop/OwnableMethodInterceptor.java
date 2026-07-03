package io.github.madamanu.ownable.spring.aop;

import io.github.madamanu.ownable.annotation.Permit;
import io.github.madamanu.ownable.core.engine.AuthorizationEngine;
import io.github.madamanu.ownable.core.exception.ErrorCodes;
import io.github.madamanu.ownable.core.exception.OwnableFailedToConfigureException;
import io.github.madamanu.ownable.core.engine.steps.ResourceLoadStep;
import io.github.madamanu.ownable.spring.resource.MethodParameterExtractor;
import io.github.madamanu.ownable.spring.resource.ResourceResolverRegistry;
import io.github.madamanu.ownable.spring.security.OwnablePrincipalOwnershipResolver;
import io.github.madamanu.ownable.spring.security.OwnershipContextProvider;
import io.github.madamanu.ownable.spring.security.SpringSecurityOwnablePrincipalProvider;
import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;
import org.springframework.aop.support.AopUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.core.annotation.AnnotationUtils;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;

/**
 * AOP MethodInterceptor for @Permit annotations.
 * 
 * Intercepts method calls to:
 * 1. Extract the resource ID from parameters
 * 2. Create an authorization engine with the correct resolver
 * 3. Run authorization check
 * 4. Allow or deny based on decision
 */
public class OwnableMethodInterceptor implements MethodInterceptor {

    private final AuthorizationEngine baseAuthorizationEngine;
    private final ResourceResolverRegistry resourceResolverRegistry;
    private final MethodParameterExtractor parameterExtractor;
    private final OwnershipContextProvider ownershipContextProvider;
    private final ParameterNameDiscoverer parameterNameDiscoverer = new DefaultParameterNameDiscoverer();

    public OwnableMethodInterceptor(
            AuthorizationEngine baseAuthorizationEngine,
            ResourceResolverRegistry resourceResolverRegistry
    ) {
        this(
                baseAuthorizationEngine,
                resourceResolverRegistry,
                new SpringSecurityOwnablePrincipalProvider(List.of(new OwnablePrincipalOwnershipResolver()))
        );
    }

    public OwnableMethodInterceptor(
            AuthorizationEngine baseAuthorizationEngine,
            ResourceResolverRegistry resourceResolverRegistry,
            OwnershipContextProvider ownershipContextProvider
    ) {
        this.baseAuthorizationEngine = baseAuthorizationEngine;
        this.resourceResolverRegistry = resourceResolverRegistry;
        this.ownershipContextProvider = ownershipContextProvider;
        this.parameterExtractor = new MethodParameterExtractor();
    }

    @Override
    public Object invoke(MethodInvocation invocation) throws Throwable {
        Method method = invocation.getMethod();
        Object target = invocation.getThis();
        Class<?> targetClass = target != null ? AopUtils.getTargetClass(target) : method.getDeclaringClass();
        Method targetMethod = AopUtils.getMostSpecificMethod(method, targetClass);
        Permit permit = AnnotationUtils.findAnnotation(targetMethod, Permit.class);

        if (permit == null) {
            permit = AnnotationUtils.findAnnotation(method, Permit.class);
        }

        if (permit == null) {
            // No @Permit annotation, proceed
            return invocation.proceed();
        }

        // Extract metadata from @Permit
        String action = permit.action();
        Class<?> resourceType = permit.resource();
        Optional<String> paramName = permit.param().isEmpty() ?
                Optional.empty() : Optional.of(permit.param());

        // Extract resource ID from method parameters
//         TODO - I don't like the way the params are extracted
        String[] parameterNames = parameterNameDiscoverer.getParameterNames(targetMethod);
        Object[] parameterValues = invocation.getArguments();

        Optional<Object> resourceId = parameterExtractor.extractResourceId(
                targetMethod,
                parameterNames,
                parameterValues,
                paramName
        );

        if (resourceId.isEmpty()) {
            throw new OwnableFailedToConfigureException(
                    ErrorCodes.RESOURCE_ID_NOT_EXTRACTED,
                    "Could not extract resource ID from method parameters for @Permit on method: " +
                            method.getName()
            );
        }

        // Get current authenticated user
        var currentAuthenticatedUser = ownershipContextProvider.resolveCurrentOwnershipContext();

        // Get appropriate resource resolver
        var resolver = resourceResolverRegistry.getResolverOrThrow(resourceType);

        // Create a temporary engine with the correct resolver for this resource type
        AuthorizationEngine authorizer = new AuthorizationEngine();
        authorizer.addStep(new ResourceLoadStep(resolver));
        // Copy the steps from the base engine (owner resolution and verification)
        authorizer.addSteps(baseAuthorizationEngine.getSteps());

        // Authorize: obtain the decision without exceptions, then translate a denial
        // into Spring Security's AccessDeniedException at this HTTP boundary.
        var decision = authorizer.check(
                action,
                resourceType,
                resourceId.get(),
                currentAuthenticatedUser
        );

        if (decision.isDenied()) {
            throw new AccessDeniedException(decision.reason());
        }

        // If we get here, authorization passed
        return invocation.proceed();
    }
}

