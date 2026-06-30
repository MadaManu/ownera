package io.github.madamanu.ownable.core.owner;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for ReflectionOwnerResolver.
 */
class ReflectionOwnerResolverTest {

    @Test
    void resolveOwner_withOwnerId_shouldResolve() {
        ReflectionOwnerResolver resolver = new ReflectionOwnerResolver();
        String expectedId = "owner-123";

        var resource = new TestResource(expectedId);
        var maybeOwnerId = resolver.resolveOwner(resource);

        assertThat(maybeOwnerId).isPresent();
        assertThat(maybeOwnerId.get().getValue()).isEqualTo(expectedId);
    }

    @Test
    void resolveOwner_withCustomPropertyName_shouldResolve() {
        String expectedId = "owner-custom";
        ReflectionOwnerResolver resolver = new ReflectionOwnerResolver("customOwnerId");

        var resource = new TestResourceCustom(expectedId);
        var maybeOwnerId = resolver.resolveOwner(resource);

        assertThat(maybeOwnerId).isPresent();
        assertThat(maybeOwnerId.get().getValue()).isEqualTo(expectedId);
    }

    @Test
    void resolveOwner_withStringUUID_shouldResolve() {
        UUID expectedId = UUID.randomUUID();
        ReflectionOwnerResolver resolver = new ReflectionOwnerResolver("stringOwnerId");

        var resource = new TestResourceString(expectedId.toString());
        var maybeOwnerId = resolver.resolveOwner(resource);

        assertThat(maybeOwnerId).isPresent();
        assertThat(maybeOwnerId.get().getValue()).isEqualTo(expectedId.toString());
    }

    @Test
    void resolveOwner_withNumericOwner_shouldResolve() {
        ReflectionOwnerResolver resolver = new ReflectionOwnerResolver("ownerId");

        var resource = new NumericOwnerResource(42L);
        var maybeOwnerId = resolver.resolveOwner(resource);

        assertThat(maybeOwnerId).isPresent();
        assertThat(maybeOwnerId.get().getValue()).isEqualTo("42");
    }

    @Test
    void resolveOwner_withNullResource_shouldReturnEmpty() {
        ReflectionOwnerResolver resolver = new ReflectionOwnerResolver();

        var maybeOwnerId = resolver.resolveOwner(null);

        assertThat(maybeOwnerId).isEmpty();
    }

    @Test
    void canResolve_withValidResource_shouldReturnTrue() {
        ReflectionOwnerResolver resolver = new ReflectionOwnerResolver();

        boolean canResolve = resolver.canResolve(TestResource.class);

        assertThat(canResolve).isTrue();
    }

    @Test
    void canResolve_withInvalidResource_shouldReturnFalse() {
        ReflectionOwnerResolver resolver = new ReflectionOwnerResolver();

        boolean canResolve = resolver.canResolve(Object.class);

        assertThat(canResolve).isFalse();
    }

    // Test fixtures
    static class TestResource {
        private final String ownerId;

        TestResource(String ownerId) {
            this.ownerId = ownerId;
        }
    }

    static class TestResourceCustom {
        private final String customOwnerId;

        TestResourceCustom(String customOwnerId) {
            this.customOwnerId = customOwnerId;
        }
    }

    static class TestResourceString {
        private final String stringOwnerId;

        TestResourceString(String stringOwnerId) {
            this.stringOwnerId = stringOwnerId;
        }
    }

    static class NumericOwnerResource {
        private final Long ownerId;

        NumericOwnerResource(Long ownerId) {
            this.ownerId = ownerId;
        }
    }
}

