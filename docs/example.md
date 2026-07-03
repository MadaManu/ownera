# Ownable CRUD Example (Before vs After)

This guide shows a practical, minimal CRUD flow for one resource and how authorization changes when adopting Ownable.

Use this as a migration template for an existing Spring Boot + Spring Security app.

## Scenario

Resource: `ProjectDocument`

Rules:
- A user can read/update/delete only their own documents.
- A created document must be owned by the authenticated user.

## Before Ownable (manual checks everywhere)

### Entity

```java
@Entity
public class ProjectDocument {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private String ownerId;
    private String title;
    private String body;

    // getters/setters
}
```

### Principal (typical app-specific principal)

```java
public class AppUser extends User {
    private final String id;

    public AppUser(String id, String username, String password,
                   Collection<? extends GrantedAuthority> authorities) {
        super(username, password, authorities);
        this.id = id;
    }

    public String getId() {
        return id;
    }
}
```

### Controller with manual checks

```java
@RestController
@RequestMapping("/api/documents")
public class ProjectDocumentController {

    private final ProjectDocumentRepository repository;

    public ProjectDocumentController(ProjectDocumentRepository repository) {
        this.repository = repository;
    }

    @PostMapping
    public ResponseEntity<ProjectDocumentDto> create(
            @RequestBody CreateDocumentRequest request,
            Authentication authentication
    ) {
        AppUser currentUser = (AppUser) authentication.getPrincipal();

        // Manual owner assignment
        ProjectDocument doc = new ProjectDocument();
        doc.setOwnerId(currentUser.getId());
        doc.setTitle(request.title());
        doc.setBody(request.body());

        ProjectDocument saved = repository.save(doc);
        return ResponseEntity.status(HttpStatus.CREATED).body(ProjectDocumentDto.from(saved));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProjectDocumentDto> read(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        AppUser currentUser = (AppUser) authentication.getPrincipal();
        ProjectDocument doc = repository.findById(id).orElseThrow();

        // Repeated ownership check
        if (!doc.getOwnerId().equals(currentUser.getId())) {
            throw new AccessDeniedException("Not your document");
        }

        return ResponseEntity.ok(ProjectDocumentDto.from(doc));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProjectDocumentDto> update(
            @PathVariable UUID id,
            @RequestBody UpdateDocumentRequest request,
            Authentication authentication
    ) {
        AppUser currentUser = (AppUser) authentication.getPrincipal();
        ProjectDocument doc = repository.findById(id).orElseThrow();

        // Repeated ownership check again
        if (!doc.getOwnerId().equals(currentUser.getId())) {
            throw new AccessDeniedException("Not your document");
        }

        doc.setTitle(request.title());
        doc.setBody(request.body());
        return ResponseEntity.ok(ProjectDocumentDto.from(repository.save(doc)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        AppUser currentUser = (AppUser) authentication.getPrincipal();
        ProjectDocument doc = repository.findById(id).orElseThrow();

        // Repeated ownership check yet again
        if (!doc.getOwnerId().equals(currentUser.getId())) {
            throw new AccessDeniedException("Not your document");
        }

        repository.delete(doc);
        return ResponseEntity.noContent().build();
    }
}
```

Main issues:
- Authorization logic duplicated across methods.
- Easy to forget checks on new endpoints.
- Harder to maintain consistent behavior.

## After Ownable (declarative checks)

## 1) What must be in place

### A. Dependency

Use `ownable-spring`:

```xml
<dependency>
    <groupId>io.github.madamanu</groupId>
    <artifactId>ownable-spring</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

### B. Resource annotations

Your resource should have:
- JPA/Spring Data ID (`@Id`)
- Ownership marker (`@Owner`)
- Ownable marker (`@Ownable`)

```java
import io.github.madamanu.ownable.annotation.Ownable;
import io.github.madamanu.ownable.annotation.Owner;

@Entity
@Ownable(ownerActions = {"READ", "UPDATE", "DELETE"})
public class ProjectDocument {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Owner
    private String ownerId;

    private String title;
    private String body;

    // getters/setters
}
```

### C. Principal mapping

The fastest path is: your authenticated principal implements `OwnablePrincipal`.

```java
import io.github.madamanu.ownable.spring.security.OwnablePrincipal;

public class AppUser extends User implements OwnablePrincipal {
    private final String id;

    public AppUser(String id, String username, String password,
                   Collection<? extends GrantedAuthority> authorities) {
        super(username, password, authorities);
        this.id = id;
    }

    @Override
    public String getId() {
        return id;
    }
}
```

If your principal cannot implement `OwnablePrincipal`, provide a custom `PrincipalOwnershipResolver<T>`.

### D. Resource lookup capability

Ownable needs to load the resource by ID for checks.

Simplest path: use a Spring Data repository.

```java
@Repository
public interface ProjectDocumentRepository extends JpaRepository<ProjectDocument, UUID> {
}
```

For special loading logic, provide a custom `ResourceResolver<ProjectDocument>`.

## 2) CRUD controller after Ownable

```java
import io.github.madamanu.ownable.annotation.Permit;

@RestController
@RequestMapping("/api/documents")
public class ProjectDocumentController {

    private final ProjectDocumentRepository repository;

    public ProjectDocumentController(ProjectDocumentRepository repository) {
        this.repository = repository;
    }

    @PostMapping
    @Permit(action = "CREATE", resource = ProjectDocument.class)
    public ResponseEntity<ProjectDocumentDto> create(
            @RequestBody CreateDocumentRequest request,
            Authentication authentication
    ) {
        AppUser currentUser = (AppUser) authentication.getPrincipal();

        // CREATE is ACL-checked by @Permit even though the resource does not exist yet.
        // You still assign owner when creating the new instance.
        ProjectDocument doc = new ProjectDocument();
        doc.setOwnerId(currentUser.getId());
        doc.setTitle(request.title());
        doc.setBody(request.body());

        ProjectDocument saved = repository.save(doc);
        return ResponseEntity.status(HttpStatus.CREATED).body(ProjectDocumentDto.from(saved));
    }

    @GetMapping("/{id}")
    @Permit(action = "READ", resource = ProjectDocument.class)
    public ResponseEntity<ProjectDocumentDto> read(@PathVariable UUID id) {
        return repository.findById(id)
                .map(doc -> ResponseEntity.ok(ProjectDocumentDto.from(doc)))
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    @Permit(action = "UPDATE", resource = ProjectDocument.class)
    public ResponseEntity<ProjectDocumentDto> update(
            @PathVariable UUID id,
            @RequestBody UpdateDocumentRequest request
    ) {
        return repository.findById(id)
                .map(doc -> {
                    doc.setTitle(request.title());
                    doc.setBody(request.body());
                    return ResponseEntity.ok(ProjectDocumentDto.from(repository.save(doc)));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @Permit(action = "DELETE", resource = ProjectDocument.class)
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        return repository.findById(id)
                .map(doc -> {
                    repository.delete(doc);
                    return ResponseEntity.noContent().build();
                })
                .orElse(ResponseEntity.notFound().build());
    }
}
```

What changed:
- Manual owner checks are gone from read/update/delete.
- `@Permit` centralizes object-level authorization.
- Controller focuses on business behavior.

## Current action semantics (important)

Ownable checks both:
- ownership (`currentUser.id == resource.ownerId`)
- owner ACL (`@Ownable(ownerActions = {...})`)

Example:
- `@Ownable(ownerActions = {"READ", "UPDATE"})`
- `@Permit(action = "READ", ...)` => owner allowed
- `@Permit(action = "DELETE", ...)` => owner denied (403)

## Exception behavior (important)

Ownable uses typed runtime exceptions with stable `ErrorCodes` values for
configuration/validation/pipeline failures (for example, missing
`ResourceResolver` or unresolved ownership context).

At the HTTP boundary, authorization denials still surface as Spring Security
`AccessDeniedException` (403).

See the full catalog: [`docs/exception-codes.md`](exception-codes.md)

## Quick checklist for adoption

- [ ] Add `ownable-spring` dependency
- [ ] Resource has `@Id`
- [ ] Resource has `@Ownable`
- [ ] Resource owner field has `@Owner`
- [ ] Auth principal implements `OwnablePrincipal` (or provide `PrincipalOwnershipResolver<T>`)
- [ ] Resource can be loaded by ID (Spring Data repository or `ResourceResolver<T>`)
- [ ] Protect resource methods with `@Permit`


