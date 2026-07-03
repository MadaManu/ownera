package io.github.madamanu.ownable.core.engine;

import io.github.madamanu.ownable.annotation.Ownable;
import io.github.madamanu.ownable.core.owner.SubjectContext;
import io.github.madamanu.ownable.core.owner.OwnerId;
import io.github.madamanu.ownable.core.owner.OwnerResolver;
import io.github.madamanu.ownable.core.engine.steps.OwnerResolutionStep;
import io.github.madamanu.ownable.core.engine.steps.OwnershipVerificationStep;
import io.github.madamanu.ownable.core.engine.steps.ResourceLoadStep;
import io.github.madamanu.ownable.core.resource.ResourceResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for the AuthorizationEngine and pipeline.
 */
class AuthorizationEngineTest {

    private static final String TEST_OWNER_ID = "owner-1111";

    private AuthorizationEngine engine;
    private ResourceResolver<?> resourceResolver;
    private OwnerResolver ownerResolver;

    @BeforeEach
    void setUp() {
        engine = new AuthorizationEngine();

        // Mock resolvers
        resourceResolver = createMockResourceResolver();
        ownerResolver = createMockOwnerResolver();

        // Configure engine with test steps
        engine.addStep(new ResourceLoadStep(resourceResolver));
        engine.addStep(new OwnerResolutionStep(ownerResolver));
        engine.addStep(new OwnershipVerificationStep());
    }

    @Test
    void check_withValidOwnership_shouldAllow() {
        UUID resourceId = UUID.randomUUID();
        SubjectContext owner = new SubjectContext(TEST_OWNER_ID);

        AuthorizationDecision decision = engine.check(
                "READ",
                String.class,
                resourceId,
                owner
        );

        assertThat(decision).isNotNull();
        assertThat(decision.isAllowed()).isTrue();
        assertThat(decision.reason()).contains("owns the resource");
    }

    @Test
    void check_withMismatchedOwnership_shouldDeny() {
        String aliceId = "alice";
        String bobId = "bob";
        UUID resourceId = UUID.randomUUID();
        SubjectContext alice = new SubjectContext(aliceId);

        // Set up resolver to return different owner
        ownerResolver = new OwnerResolver() {
            @Override
            public Optional<OwnerId> resolveOwner(Object resource) {
                return Optional.of(new OwnerId(bobId));
            }

            @Override
            public boolean canResolve(Class<?> resourceType) {
                return true;
            }
        };

        engine.clearSteps();
        engine.addStep(new ResourceLoadStep(resourceResolver));
        engine.addStep(new OwnerResolutionStep(ownerResolver));
        engine.addStep(new OwnershipVerificationStep());

        AuthorizationDecision decision = engine.check(
                "READ",
                String.class,
                resourceId,
                alice
        );

        assertThat(decision.isDenied()).isTrue();
        assertThat(decision.reason()).contains("does not own this");
    }

    @Test
    void check_withOwnerAclAllowingAction_shouldAllow() {
        AuthorizationDecision decision = engine.check(
                "READ",
                ReadOnlyResource.class,
                UUID.randomUUID(),
                new SubjectContext(TEST_OWNER_ID)
        );

        assertThat(decision.isAllowed()).isTrue();
    }

    @Test
    void check_withOwnerAclDenyingAction_shouldDenyEvenIfUserOwnsResource() {
        AuthorizationDecision decision = engine.check(
                "DELETE",
                ReadOnlyResource.class,
                UUID.randomUUID(),
                new SubjectContext(TEST_OWNER_ID)
        );

        assertThat(decision.isDenied()).isTrue();
        assertThat(decision.reason()).contains("not allowed to perform action DELETE");
    }

    @Test
    void check_withMissingResource_shouldDeny() {
        String userId = "owner-404";
        UUID resourceId = UUID.randomUUID();
        SubjectContext owner = new SubjectContext(userId);

        // Set up resolver to return empty
        resourceResolver = new ResourceResolver<Object>() {
            @Override
            public Optional<Object> findById(Object id) {
                return Optional.empty();
            }

            @Override
            public Class<Object> getResourceType() {
                return Object.class;
            }
        };

        engine.clearSteps();
        engine.addStep(new ResourceLoadStep(resourceResolver));
        engine.addStep(new OwnerResolutionStep(ownerResolver));
        engine.addStep(new OwnershipVerificationStep());

        AuthorizationDecision decision = engine.check(
                "READ",
                String.class,
                resourceId,
                owner
        );

        assertThat(decision.isDenied()).isTrue();
        assertThat(decision.reason()).contains("Resource not found");
    }

    @Test
    void check_whenAllowed_shouldNotifyListenerOnDecision() {
        RecordingListener listener = new RecordingListener();
        engine.addListener(listener);

        AuthorizationDecision decision = engine.check(
                "READ",
                String.class,
                UUID.randomUUID(),
                new SubjectContext(TEST_OWNER_ID)
        );

        assertThat(listener.decision).isSameAs(decision);
        assertThat(decision.isAllowed()).isTrue();
    }

    @Test
    void check_whenDeniedByStep_shouldNotifyListenerOnDecision() {
        ownerResolver = new OwnerResolver() {
            @Override
            public Optional<OwnerId> resolveOwner(Object resource) {
                return Optional.of(new OwnerId("someone-else"));
            }

            @Override
            public boolean canResolve(Class<?> resourceType) {
                return true;
            }
        };

        engine.clearSteps();
        engine.addStep(new ResourceLoadStep(resourceResolver));
        engine.addStep(new OwnerResolutionStep(ownerResolver));
        engine.addStep(new OwnershipVerificationStep());

        RecordingListener listener = new RecordingListener();
        engine.addListener(listener);

        AuthorizationDecision decision = engine.check(
                "READ",
                String.class,
                UUID.randomUUID(),
                new SubjectContext("alice")
        );

        // Deny is a first-class decision: onDecision sees it.
        assertThat(decision.isDenied()).isTrue();
        assertThat(decision.reason()).contains("does not own");
        assertThat(listener.decision).isSameAs(decision);
    }

    @Test
    void check_whenNoDecisionMade_shouldDefaultDeny() {
        // An engine with no steps reaches the default-deny path.
        engine.clearSteps();

        RecordingListener listener = new RecordingListener();
        engine.addListener(listener);

        AuthorizationDecision decision = engine.check(
                "READ",
                String.class,
                UUID.randomUUID(),
                new SubjectContext(TEST_OWNER_ID)
        );

        assertThat(decision.isDenied()).isTrue();
        assertThat(decision.reason()).contains("No authorization decision was made");
        assertThat(listener.decision).isSameAs(decision);
    }

    @Test
    void check_whenListenerThrows_shouldNotAffectOutcome() {
        engine.addListener(new AuthorizationListener() {
            @Override
            public void onDecision(AuthorizationContext context, AuthorizationDecision decision) {
                throw new IllegalStateException("listener boom");
            }
        });

        AuthorizationDecision decision = engine.check(
                "READ",
                String.class,
                UUID.randomUUID(),
                new SubjectContext(TEST_OWNER_ID)
        );

        assertThat(decision.isAllowed()).isTrue();
    }

    /**
     * Captures the decision the engine reports to listeners.
     */
    private static final class RecordingListener implements AuthorizationListener {
        private AuthorizationDecision decision;

        @Override
        public void onDecision(AuthorizationContext context, AuthorizationDecision decision) {
            this.decision = decision;
        }
    }

    private ResourceResolver<?> createMockResourceResolver() {
        return new ResourceResolver<Object>() {
            @Override
            public Optional<Object> findById(Object id) {
                return Optional.of("mock-resource");
            }

            @Override
            public Class<Object> getResourceType() {
                return Object.class;
            }
        };
    }

    private OwnerResolver createMockOwnerResolver() {
        return new OwnerResolver() {
            @Override
            public Optional<OwnerId> resolveOwner(Object resource) {
                // Return the same ID for testing
                return Optional.of(new OwnerId(TEST_OWNER_ID));
            }

            @Override
            public boolean canResolve(Class<?> resourceType) {
                return true;
            }
        };
    }

    @Ownable(ownerActions = {"READ"})
    private static final class ReadOnlyResource {
    }
}

