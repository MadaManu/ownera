package io.github.madamanu.ownable.example.controller.dto;

import io.github.madamanu.ownable.example.model.BlogPost;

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