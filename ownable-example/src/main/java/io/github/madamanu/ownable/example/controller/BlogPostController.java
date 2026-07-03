package io.github.madamanu.ownable.example.controller;

import io.github.madamanu.ownable.annotation.Permit;
import io.github.madamanu.ownable.example.controller.dto.CreateBlogPostRequest;
import io.github.madamanu.ownable.example.controller.dto.BlogPostDto;
import io.github.madamanu.ownable.example.controller.dto.UpdateBlogPostRequest;
import io.github.madamanu.ownable.example.model.BlogPost;
import io.github.madamanu.ownable.example.repository.BlogPostRepository;
import io.github.madamanu.ownable.example.security.AppUser;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * REST API for BlogPost management.
 * 
 * <p><b>Authorization Pattern:</b></p>
 * <ul>
 *   <li><b>CREATE:</b> Gated by Spring Security @PreAuthorize. Only authenticated users can create posts.
 *     After creation, the current user becomes the owner.</li>
 *   <li><b>READ/UPDATE/DELETE:</b> Gated by Ownable @Permit. User must own the resource AND the action
 *     must be allowed in@Ownable(ownerActions={...}). Checked automatically, no manual code needed.</li>
 * </ul>
 * 
 * <p><b>Why this split?</b></p>
 * <ul>
 *   <li>Spring Security handles coarse-grained, role-based checks: "Can any authenticated user create?"</li>
 *   <li>Ownable handles fine-grained, instance-level checks: "Can THIS user act on THIS specific post?"</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/posts")
public class BlogPostController {

    private final BlogPostRepository repository;

    public BlogPostController(BlogPostRepository repository) {
        this.repository = repository;
    }

    /**
     * Create a blog post owned by the authenticated user.
     * 
     * <p><b>Authorization:</b> Handled by Spring Security @PreAuthorize.
     * Why not @Permit?</p>
     * <ul>
     *   <li>@Permit requires an existing resource instance to authorize against.</li>
     *   <li>At creation time, the resource doesn't exist yet.</li>
     *   <li>@PreAuthorize answers: "Is the current user allowed to create ANY post?" (role-based)</li>
     *   <li>@Permit answers: "Can the current user access THIS POST?" (instance-level, used for READ/UPDATE/DELETE)</li>
     * </ul>
     * 
     * <p><b>Pattern:</b> After creation, the new post is automatically owned by the authenticated user
     * (via currentUser.getId()). Subsequent READ/UPDATE/DELETE calls are protected by @Permit.</p>
     * 
     * @param request the blog post creation request
     * @param authentication Spring Security authentication (contains current user)
     * @return HTTP 201 with the created blog post
     */
    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<BlogPostDto> createPost(
            @RequestBody CreateBlogPostRequest request,
            Authentication authentication
    ) {
        AppUser currentUser = (AppUser) authentication.getPrincipal();

        BlogPost post = new BlogPost(currentUser.getId(), request.title(), request.content());
        BlogPost created = repository.save(post);
        return ResponseEntity.status(HttpStatus.CREATED).body(BlogPostDto.fromEntity(created));
    }

    /**
     * Get a blog post.
     * 
     * Authorization: User must own the post and the action must be allowed by
     * BlogPost's @Ownable(ownerActions = {...}) ACL. Handled automatically by @Permit.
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
     * Update a blog post.
     */
    @PutMapping("/{id}")
    @Permit(action = "UPDATE", resource = BlogPost.class)
    public ResponseEntity<BlogPostDto> updatePost(
            @PathVariable UUID id,
            @RequestBody UpdateBlogPostRequest request
    ) {
        return repository.findById(id)
                .map(post -> {
                    post.setTitle(request.title());
                    post.setContent(request.content());
                    return ResponseEntity.ok(BlogPostDto.fromEntity(repository.save(post)));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Delete a blog post.
     */
    @DeleteMapping("/{id}")
    @Permit(action = "DELETE", resource = BlogPost.class)
    public ResponseEntity<Void> deletePost(@PathVariable UUID id) {
        BlogPost post = repository.findById(id).orElse(null);
        if (post == null) {
            return ResponseEntity.notFound().build();
        }

        repository.delete(post);
        return ResponseEntity.noContent().build();
    }


}

