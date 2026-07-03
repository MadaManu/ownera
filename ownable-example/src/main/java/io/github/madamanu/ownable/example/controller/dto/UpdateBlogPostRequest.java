package io.github.madamanu.ownable.example.controller.dto;

/**
 * Request payload for updating a blog post.
 */
public record UpdateBlogPostRequest(
        String title,
        String content
) {
}

