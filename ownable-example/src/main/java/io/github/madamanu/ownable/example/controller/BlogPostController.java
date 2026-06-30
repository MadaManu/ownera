package io.github.madamanu.ownable.example.controller;

import io.github.madamanu.ownable.annotation.Permit;
import io.github.madamanu.ownable.example.model.BlogPost;
import io.github.madamanu.ownable.example.repository.BlogPostRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * REST API for BlogPost management.
 * 
 * The @Permit annotation provides automatic ownership-based authorization.
 * No manual authorization code needed!
 */
@RestController
@RequestMapping("/api/posts")
public class BlogPostController {

    private final BlogPostRepository repository;

    public BlogPostController(BlogPostRepository repository) {
        this.repository = repository;
    }

    /**
     * Get a blog post.
     * 
     * Authorization: User must own the post. Handled automatically by @Permit.
     * 
     * Example:
     * - Alice gets her post: 200 OK
     * - Alice gets Bob's post: 403 Forbidden
     */
    @GetMapping("/{id}")
    @Permit(action = "READ", resource = BlogPost.class)
    public ResponseEntity<BlogPostDto> getPost(@PathVariable UUID id) {
        return repository.findById(id)
                .map(post -> ResponseEntity.ok(BlogPostDto.fromEntity(post)))
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * DTO for API responses.
     */
    public record BlogPostDto(
            String id,
            String title,
            String content,
            String createdAt
    ) {
        public static BlogPostDto fromEntity(BlogPost post) {
            return new BlogPostDto(
                    post.getId().toString(),
                    post.getTitle(),
                    post.getContent(),
                    post.getCreatedAt().toString()
            );
        }
    }
}

