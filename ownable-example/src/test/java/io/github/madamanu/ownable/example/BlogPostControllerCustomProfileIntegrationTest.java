package io.github.madamanu.ownable.example;

import io.github.madamanu.ownable.example.model.BlogPost;
import io.github.madamanu.ownable.example.repository.BlogPostRepository;
import io.github.madamanu.ownable.example.security.SecurityConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests for custom-profile Ownable setup.
 *
 * Uses the "custom" profile so the example runs with explicit custom
 * ResourceResolver and OwnerResolver beans.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("custom")
class BlogPostControllerCustomProfileIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BlogPostRepository repository;

    private UUID alicePostId;
    private UUID bobPostId;

    @BeforeEach
    void setUp() {
        repository.deleteAll();

        BlogPost alicePost = new BlogPost(
                SecurityConfig.getAliceId(),
                "Alice's Post",
                "Content from Alice"
        );
        BlogPost bobPost = new BlogPost(
                SecurityConfig.getBobId(),
                "Bob's Post",
                "Content from Bob"
        );

        alicePostId = repository.save(alicePost).getId();
        bobPostId = repository.save(bobPost).getId();
    }

    @Test
    void getPost_ownerAccessesOwnPost_shouldReturn200() throws Exception {
        mockMvc.perform(
                get("/api/posts/" + alicePostId)
                        .with(httpBasic("alice", "alice123"))
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Alice's Post"));
    }

    @Test
    void getPost_userAccessesOtherUserPost_shouldReturn403() throws Exception {
        mockMvc.perform(
                get("/api/posts/" + bobPostId)
                        .with(httpBasic("alice", "alice123"))
        )
                .andExpect(status().isForbidden());
    }

    @Test
    void getPost_unauthenticated_shouldReturn401() throws Exception {
        mockMvc.perform(get("/api/posts/" + alicePostId))
                .andExpect(status().isUnauthorized());
    }
}

