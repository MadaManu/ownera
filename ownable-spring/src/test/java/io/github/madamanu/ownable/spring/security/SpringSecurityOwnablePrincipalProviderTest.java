package io.github.madamanu.ownable.spring.security;

import io.github.madamanu.ownable.core.exception.OwnableFailedToConfigureException;
import io.github.madamanu.ownable.core.owner.SubjectContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for SpringSecurityOwnablePrincipalProvider.
 */
class SpringSecurityOwnablePrincipalProviderTest {

    private SpringSecurityOwnablePrincipalProvider provider;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        provider = new SpringSecurityOwnablePrincipalProvider(List.of(new OwnablePrincipalOwnershipResolver()));
    }

    @Test
    void getCurrentPrincipal_withValidPrincipal_shouldReturnIt() {
        String userId = "alice";
        OwnablePrincipal principal = mock(OwnablePrincipal.class);
        when(principal.getId()).thenReturn(userId);

        Authentication auth = mock(Authentication.class);
        when(auth.isAuthenticated()).thenReturn(true);
        when(auth.getPrincipal()).thenReturn(principal);

        SecurityContextHolder.setContext(new SecurityContextImpl(auth));

        var result = provider.getCurrentPrincipal(OwnablePrincipal.class);

        assertThat(result).isPresent();
        assertThat(result.get()).isEqualTo(principal);
    }

    @Test
    void getCurrentPrincipal_withoutAuthentication_shouldReturnEmpty() {
        var result = provider.getCurrentPrincipal(OwnablePrincipal.class);

        assertThat(result).isEmpty();
    }

    @Test
    void getCurrentPrincipal_withNonOwnablePrincipal_shouldReturnEmpty() {
        Authentication auth = mock(Authentication.class);
        when(auth.isAuthenticated()).thenReturn(true);
        when(auth.getPrincipal()).thenReturn("string-principal");

        SecurityContextHolder.setContext(new SecurityContextImpl(auth));

        var result = provider.getCurrentPrincipal(OwnablePrincipal.class);

        assertThat(result).isEmpty();
    }

    @Test
    void getCurrentOwnershipContext_withValidPrincipal_shouldReturnContext() {
        String userId = "alice";
        OwnablePrincipal principal = mock(OwnablePrincipal.class);
        when(principal.getId()).thenReturn(userId);

        Authentication auth = mock(Authentication.class);
        when(auth.isAuthenticated()).thenReturn(true);
        when(auth.getPrincipal()).thenReturn(principal);

        SecurityContextHolder.setContext(new SecurityContextImpl(auth));

        var context = provider.resolveCurrentOwnershipContext();

        assertThat(context).isNotNull();
        assertThat(context.getSubjectId()).isEqualTo(userId);
    }

    @Test
    void getCurrentOwnershipContext_withoutAuthentication_shouldThrow() {
        assertThatThrownBy(() ->
                provider.resolveCurrentOwnershipContext()
        ).isInstanceOf(OwnableFailedToConfigureException.class)
                .hasMessageContaining("OWNERSHIP_CONTEXT_NOT_RESOLVED")
                .hasMessageContaining("No OwnershipContext could be resolved");
    }

    @Test
    void resolveCurrentOwnershipContext_withCustomPrincipalResolver_shouldReturnContext() {
        String userId = "user-123";
        CustomPrincipal principal = new CustomPrincipal(userId, "alice");

        Authentication auth = mock(Authentication.class);
        when(auth.isAuthenticated()).thenReturn(true);
        when(auth.getPrincipal()).thenReturn(principal);

        SecurityContextHolder.setContext(new SecurityContextImpl(auth));

        SpringSecurityOwnablePrincipalProvider customProvider = new SpringSecurityOwnablePrincipalProvider(
                List.of(new CustomPrincipalOwnershipResolver())
        );

        var context = customProvider.resolveCurrentOwnershipContext();

        assertThat(context.getSubjectId()).isEqualTo(userId);
        assertThat(context.getSubjectName()).isEqualTo("alice");
    }

    @Test
    void resolveCurrentOwnershipContext_withoutMatchingResolver_shouldThrow() {
        Authentication auth = mock(Authentication.class);
        when(auth.isAuthenticated()).thenReturn(true);
        when(auth.getPrincipal()).thenReturn(new CustomPrincipal("user-123", "alice"));

        SecurityContextHolder.setContext(new SecurityContextImpl(auth));

        assertThatThrownBy(() -> provider.resolveCurrentOwnershipContext())
                .isInstanceOf(OwnableFailedToConfigureException.class)
                .hasMessageContaining("OWNERSHIP_CONTEXT_NOT_RESOLVED")
                .hasMessageContaining("Register a PrincipalOwnershipResolver");
    }

    private record CustomPrincipal(String id, String username) {
    }

    private static class CustomPrincipalOwnershipResolver implements PrincipalOwnershipResolver<CustomPrincipal> {

        @Override
        public Class<CustomPrincipal> getPrincipalType() {
            return CustomPrincipal.class;
        }

        @Override
        public Optional<SubjectContext> resolve(CustomPrincipal principal) {
            return Optional.of(new SubjectContext(
                    principal.id(),
                    principal.username()
            ));
        }
    }
}

