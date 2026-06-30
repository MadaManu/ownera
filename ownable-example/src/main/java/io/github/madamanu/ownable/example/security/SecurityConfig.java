package io.github.madamanu.ownable.example.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Map;

/**
 * Security configuration for the example application.
 * Sets up two test users:
 * - alice (owns certain posts)
 * - bob (owns other posts)
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String ALICE_ID = "alice";
    private static final String BOB_ID = "bob";

    /**
     * Create in-memory user details service with test users.
     */
    @Bean
    public UserDetailsService userDetailsService(PasswordEncoder passwordEncoder) {
        Map<String, AppUser> usersByUsername = Map.of(
                "alice", AppUser.of(ALICE_ID, "alice", passwordEncoder.encode("alice123")),
                "bob", AppUser.of(BOB_ID, "bob", passwordEncoder.encode("bob123"))
        );

        return username -> {
            AppUser user = usersByUsername.get(username);
            if (user == null) {
                throw new UsernameNotFoundException("User not found: " + username);
            }
            return AppUser.of(user.getId(), user.getUsername(), user.getPassword());
        };
    }

    /**
     * Password encoder.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Security filter chain.
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(authz -> authz
                        .anyRequest().authenticated()
                )
                .httpBasic(basic -> {});

        return http.build();
    }

    // Static IDs for testing
    public static String getAliceId() {
        return ALICE_ID;
    }

    public static String getBobId() {
        return BOB_ID;
    }
}

