package io.github.madamanu.ownable.spring.aop;

import io.github.madamanu.ownable.annotation.Permit;
import io.github.madamanu.ownable.core.engine.AuthorizationEngine;
import io.github.madamanu.ownable.core.exception.ErrorCodes;
import io.github.madamanu.ownable.core.exception.OwnableFailedToConfigureException;
import io.github.madamanu.ownable.core.engine.steps.ResourceLoadStep;
import io.github.madamanu.ownable.core.engine.steps.OwnerResolutionStep;
import io.github.madamanu.ownable.core.engine.steps.OwnerACLVerificationStep;
import io.github.madamanu.ownable.core.owner.OwnerResolver;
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
  * <p>This interceptor handles resource-instance authorization checks for READ, UPDATE, and DELETE operations
  * only (not CREATE). It enforces ownership-based access control at the method level.</p>
  * 
  * <p><b>How it works:</b></p>
  * <ol>
  *   <li>Detects @Permit annotations on method calls</li>
  *   <li>Extracts the resource ID from method parameters</li>
  *   <li>Builds an authorization engine with three steps:
  *       <ul>
  *         <li>ResourceLoadStep - loads the resource using the appropriate resolver</li>
  *         <li>OwnerResolutionStep - extracts the owner ID from the loaded resource</li>
  *   <li>OwnerACLVerificationStep - verifies the current user owns the resource and action is allowed by owner-level ACL</li>
  *       </ul>
  *   </li>
  *   <li>Checks authorization and maps denial to HTTP 403</li>
  * </ol>
  * 
  * <p><b>Why not CREATE?</b> When a resource is being created, it doesn't exist yet. Therefore,
  * Ownable cannot verify ownership of a non-existent resource. Creation authorization belongs to
  * the endpoint layer via Spring Security @PreAuthorize (e.g., @PreAuthorize("isAuthenticated()")).
  * After creation, the application assigns the new instance to the current user as owner.
  * See the example application for the pattern.</p>
  * 
  * <p><b>Contract:</b>
  * - Spring Security gate: "Can you call this endpoint?" (authentication + coarse-grained checks)
  * - Ownable @Permit gate: "Can you act on THIS specific resource?" (fine-grained instance-level)
  * </p>
  */
public class OwnableMethodInterceptor implements MethodInterceptor {

    private final OwnerResolver ownerResolver;
    private final ResourceResolverRegistry resourceResolverRegistry;
    private final MethodParameterExtractor parameterExtractor;
    private final OwnershipContextProvider ownershipContextProvider;
    private final ParameterNameDiscoverer parameterNameDiscoverer = new DefaultParameterNameDiscoverer();

    public OwnableMethodInterceptor(
            OwnerResolver ownerResolver,
            ResourceResolverRegistry resourceResolverRegistry
    ) {
        this(
                ownerResolver,
                resourceResolverRegistry,
                new SpringSecurityOwnablePrincipalProvider(List.of(new OwnablePrincipalOwnershipResolver()))
        );
    }

    public OwnableMethodInterceptor(
            OwnerResolver ownerResolver,
            ResourceResolverRegistry resourceResolverRegistry,
            OwnershipContextProvider ownershipContextProvider
    ) {
        this.ownerResolver = ownerResolver;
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

        Object resolvedResourceId = resourceId.get();

        // Get current authenticated user
        var currentAuthenticatedUser = ownershipContextProvider.resolveCurrentOwnershipContext();

        // Get appropriate resource resolver for this resource type
        var resourceResolver = resourceResolverRegistry.getResolverOrThrow(resourceType);

        // Build authorization engine with all steps for this request
        AuthorizationEngine authorizationEngine = new AuthorizationEngine()
                .addStep(new ResourceLoadStep(resourceResolver))
                .addStep(new OwnerResolutionStep(ownerResolver))
                .addStep(new OwnerACLVerificationStep());

        // Authorize: obtain the decision without exceptions, then translate a denial
        // into Spring Security's AccessDeniedException at this HTTP boundary.
        var decision = authorizationEngine.check(
                action,
                resourceType,
                resolvedResourceId,
                currentAuthenticatedUser
        );

        if (decision.isDenied()) {
            throw new AccessDeniedException(decision.reason());
        }

        // If we get here, authorization passed
        return invocation.proceed();
    }
}

