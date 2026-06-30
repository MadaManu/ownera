package io.github.madamanu.ownable.example;

import io.github.madamanu.ownable.example.model.BlogPost;
import io.github.madamanu.ownable.example.repository.BlogPostRepository;
import io.github.madamanu.ownable.example.security.SecurityConfig;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/**
 * Example Spring Boot application demonstrating Ownable usage.
 * 
 * This app creates two users (Alice and Bob) and two blog posts,
 * one owned by each user. Try calling the API with different credentials
 * to see Ownable's authorization in action.
 * 
 * Example:
 * - curl -u alice:alice123 http://localhost:8080/api/posts/[alice-post-id]
 *   → 200 OK (Alice accessing her post)
 * 
 * - curl -u alice:alice123 http://localhost:8080/api/posts/[bob-post-id]
 *   → 403 Forbidden (Alice accessing Bob's post, denied by Ownable)
 */
@SpringBootApplication
public class OwnableExampleApplication {

    public static void main(String[] args) {
        SpringApplication.run(OwnableExampleApplication.class, args);
    }

    /**
     * Initialize sample data.
     */
    @Bean
    public CommandLineRunner initData(BlogPostRepository repository) {
        return args -> {
            // Create posts owned by Alice
            BlogPost alicePost = new BlogPost(
                    SecurityConfig.getAliceId(),
                    "Alice's First Post",
                    "This is Alice's awesome blog post about Spring Security and Ownable."
            );
            
            // Create posts owned by Bob
            BlogPost bobPost = new BlogPost(
                    SecurityConfig.getBobId(),
                    "Bob's Technical Guide",
                    "Bob shares his expertise on object-level authorization."
            );

            repository.save(alicePost);
            repository.save(bobPost);

            System.out.println("\n========================================");
            System.out.println("Ownable Example Application Started");
            System.out.println("========================================");
            System.out.println("Test users created:");
            System.out.println("  alice:alice123 (can access their own posts)");
            System.out.println("  bob:bob123 (can access their own posts)");
            System.out.println("\nTry these commands:");
            System.out.println("  curl -u alice:alice123 http://localhost:8080/api/posts/" + alicePost.getId());
            System.out.println("    → 200 OK (Alice's own post)");
            System.out.println("  curl -u alice:alice123 http://localhost:8080/api/posts/" + bobPost.getId());
            System.out.println("    → 403 Forbidden (Bob's post, denied by Ownable)");
            System.out.println("\nServer running on http://localhost:8080");
            System.out.println("========================================\n");
        };
    }
}

