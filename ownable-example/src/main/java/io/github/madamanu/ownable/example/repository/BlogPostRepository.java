package io.github.madamanu.ownable.example.repository;

import io.github.madamanu.ownable.example.model.BlogPost;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

/**
 * Repository for BlogPost domain model.
 */
@Repository
public interface BlogPostRepository extends JpaRepository<BlogPost, UUID> {
}

