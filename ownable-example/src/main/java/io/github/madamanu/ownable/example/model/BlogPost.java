package io.github.madamanu.ownable.example.model;

import io.github.madamanu.ownable.annotation.Ownable;
import io.github.madamanu.ownable.annotation.Owner;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Example domain model: A blog post that can be owned by a user.
 * 
 * The @Ownable annotation specifies which actions owners are allowed to perform on this resource.
 * Note: CREATE is not included because creation is handled by Spring Security at the endpoint level,
 * not by Ownable at the resource level.
 * 
 * @see io.github.madamanu.ownable.example.controller.BlogPostController#createPost(CreateBlogPostRequest, Authentication)
 */
@Entity
@Ownable(ownerActions = {"READ", "UPDATE", "DELETE"})
public class BlogPost {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Owner
    private String ownerId;

    private String title;

    private String content;

    private LocalDateTime createdAt;

    // Empty constructor for JPA
    public BlogPost() {
    }

    public BlogPost(String ownerId, String title, String content) {
        this.ownerId = ownerId;
        this.title = title;
        this.content = content;
        this.createdAt = LocalDateTime.now();
    }

    // Getters and setters
    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(String ownerId) {
        this.ownerId = ownerId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return "BlogPost{" +
                "id=" + id +
                ", ownerId=" + ownerId +
                ", title='" + title + '\'' +
                '}';
    }
}

