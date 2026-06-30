package io.github.madamanu.ownable.core.engine;

import io.github.madamanu.ownable.core.owner.SubjectContext;
import io.github.madamanu.ownable.core.owner.OwnerId;
import io.github.madamanu.ownable.core.resource.ResourceResolutionContext;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Context object that flows through the authorization pipeline.
 * It accumulates data at each step and can be used by future steps.
 * 
 * This design allows for caching, request-scoped data sharing,
 * and extensibility for future pipeline steps.
 */
public class AuthorizationContext {

    private final String action;
    private final Class<?> resourceType;
    private final Object resourceId;
    
    private SubjectContext currentSubject;
    private Object loadedResource;
    private OwnerId resourceOwnerId;
    private AuthorizationDecision decision;

    // For caching and extensibility
    private final Map<String, Object> attributes = new HashMap<>();

    public AuthorizationContext(String action, Class<?> resourceType, Object resourceId) {
        this.action = Objects.requireNonNull(action, "action cannot be null");
        this.resourceType = Objects.requireNonNull(resourceType, "resourceType cannot be null");
        this.resourceId = Objects.requireNonNull(resourceId, "resourceId cannot be null");
    }

    // Getters
    public String getAction() {
        return action;
    }

    public Class<?> getResourceType() {
        return resourceType;
    }

    public Object getResourceId() {
        return resourceId;
    }

    public SubjectContext getCurrentSubject() {
        return currentSubject;
    }

    public Object getLoadedResource() {
        return loadedResource;
    }

    public OwnerId getResourceOwnerId() {
        return resourceOwnerId;
    }

    public AuthorizationDecision getDecision() {
        return decision;
    }

    public ResourceResolutionContext getResourceResolutionContext() {
        return new ResourceResolutionContext(resourceId, resourceType);
    }

    // Setters (for pipeline steps to populate)
    public void setCurrentSubject(SubjectContext currentSubject) {
        this.currentSubject = currentSubject;
    }

    public void setLoadedResource(Object loadedResource) {
        this.loadedResource = loadedResource;
    }

    public void setResourceOwnerId(OwnerId resourceOwnerId) {
        this.resourceOwnerId = resourceOwnerId;
    }

    public void setDecision(AuthorizationDecision decision) {
        this.decision = decision;
    }

    // Attribute support for extensibility
    public void setAttribute(String key, Object value) {
        attributes.put(key, value);
    }

    public Object getAttribute(String key) {
        return attributes.get(key);
    }

    public Object getAttribute(String key, Object defaultValue) {
        return attributes.getOrDefault(key, defaultValue);
    }

    @Override
    public String toString() {
        return "AuthorizationContext{" +
                "action='" + action + '\'' +
                ", resourceType=" + resourceType.getSimpleName() +
                ", resourceId=" + resourceId +
                ", currentOwner=" + currentSubject +
                ", resourceOwnerId=" + resourceOwnerId +
                ", decision=" + decision +
                '}';
    }
}

