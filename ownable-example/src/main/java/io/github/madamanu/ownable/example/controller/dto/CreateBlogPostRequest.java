package io.github.madamanu.ownable.example.controller.dto;

/**
 * Request payload for creating a blog post.
 */
public record CreateBlogPostRequest(
        String title,
        String content
) {
}

