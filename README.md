# Ownable - Object-Level Authorization for Spring Boot

![Ownable Logo](assets/logo.png)

> Spring Security protects endpoints.
> 
> **Ownable protects objects.**


## The Problem

Manual authorization checks are boilerplate:

```java
@GetMapping("/cars/{id}")
public CarDto get(@PathVariable UUID id) {
    Car car = carRepository.findById(id).orElseThrow();
    
    // ❌ Repeated in every method
    if (!car.getOwnerId().equals(currentUser.getId())) {
        throw new AccessDeniedException(...);
    }
    
    return CarDto.fromEntity(car);
}
```

## The Solution

Declare authorization intent. Ownable handles the rest:

```java
@GetMapping("/cars/{id}")
@Permit(action = "READ", resource = Car.class)
public CarDto get(@PathVariable UUID id) {
    // ✅ Automatic authorization
    // User doesn't own? 403 Forbidden before your method runs
    Car car = carRepository.findById(id).orElseThrow();
    return CarDto.fromEntity(car);
}

@PostMapping
@PreAuthorize("isAuthenticated()")  // ← Spring Security, not Ownable
public ResponseEntity<CarDto> create(@RequestBody CreateCarRequest request, Authentication auth) {
    // ✅ Spring Security checks authentication; Ownable handles READ/UPDATE/DELETE
    // Create is endpoint-level gating; after creation, the app sets owner
    AppUser user = (AppUser) auth.getPrincipal();
    Car car = new Car(user.getId(), request.name());
    carRepository.save(car);
    return ResponseEntity.status(HttpStatus.CREATED).body(CarDto.fromEntity(car));
}

```java
@Ownable(ownerActions = {"READ", "UPDATE"})
@Entity
public class Car {
    @Owner
    private String ownerId;
}
```

`@Permit(action = "...")` is now evaluated against `@Ownable(ownerActions = {...})`.

**Note:** CREATE is intentionally omitted from Ownable. See [Philosophy](#philosophy) for why.

## Vision

Spring Security answers: *"Can this authenticated user call this endpoint?"*

**Ownable answers: "Can this authenticated user access THIS object?"**

Ownable is a lightweight Spring Boot library that adds object-level (instance-level) authorization on top of Spring Security. It solves the missing layer between endpoint protection and business logic.

## Philosophy

- **Authentication** → Spring Security
- **Endpoint Authorization** (Role-based, CREATE) → Spring Security
- **Instance/Object Authorization** (Ownership, instance-level ACLs) → **Ownable**

Ownable extends Spring Security, never replaces it.

### Why CREATE is not in Ownable

**TL;DR:** At creation time, there's no existing resource to authorize against.

**The full story:**

When you create a resource, it doesn't exist yet. Ownable verifies access to *existing* resources:
- "Does Alice own THIS post?" → Ownable ✅
- "Can Alice create ANY post?" → requires endpoint-level check → Spring Security ✅

Example flow:
```
POST /cars
  ↓
@PreAuthorize("hasRole('USER')")  ← Spring Security: "Is user authenticated?"
  ↓
Application creates Car(owner=currentUser)
  ↓
GET /cars/{id}
  ↓
@Permit(action="READ", resource=Car)  ← Ownable: "Does user own THIS car?"
```

This separation keeps concerns clean: Spring Security handles coarse-grained policy ("who can do what?"), and Ownable handles fine-grained policy ("who owns what?").

## Features

- ✅ **Ownership-based authorization** - User may access if they own the object
- ✅ **Owner action ACLs** - Restrict owner actions per resource type (`@Ownable(ownerActions = {...})`)
- ✅ **Annotation-driven** - `@Permit` replaces manual checks
- ✅ **Zero configuration** - Works out-of-the-box
- ✅ **Automatic resource resolution** - Loads via ResourceResolver
- ✅ **Automatic owner detection** - Finds owner field via reflection
- ✅ **Pipeline architecture** - Designed for extensibility
- ✅ **Type-safe** - Full compile-time checking
- ✅ **Spring Security integration** - Never replaces, only extends

## Getting Started

Choose the path that matches your project:

### Path A: Add Ownable to an existing Spring Boot app

Best for apps that already have entities, repositories, and Spring Security.

1. Add the dependency

   Ownable's Spring integration lives in the `ownable-spring` artifact, which
   transitively brings in `ownable-core` and `ownable-annotations`.

   Maven:

   ```xml
   <dependency>
       <groupId>io.github.madamanu</groupId>
       <artifactId>ownable-spring</artifactId>
       <version>0.1.0-SNAPSHOT</version>
   </dependency>
   ```

   Gradle:

   ```gradle
   dependencies {
       implementation("io.github.madamanu:ownable-spring:0.1.0-SNAPSHOT")
   }
   ```

2. Mark your entity as ownable

   ```java
   @Ownable(ownerActions = {"READ", "UPDATE"})
   @Entity
   public class Car {
       @Owner
       private String ownerId;
       // ...
   }
   ```

3. Protect methods with `@Permit`

   ```java
   @GetMapping("/{id}")
   @Permit(action = "READ", resource = Car.class)
   public CarDto getCar(@PathVariable UUID id) {
       return carService.getCar(id);
   }
   ```

4. Run and verify

   That's it for the happy path. In most Spring Boot + Spring Data + Spring Security
   apps, no extra Ownable configuration is required.

   If you need to customize resource loading, owner resolution, or principal mapping,
   jump to [Configuration options](#configuration-options).

### Path B: Start from the example app

Best for learning or for a quick proof of concept.

- Default mode shows pure autodetection: Spring Data repository discovery + resource `@Id` detection + reflection-based owner lookup.
- `custom` profile shows how to override Ownable defaults with explicit beans.

Run the example docs here: [`ownable-example/README.md`](ownable-example/README.md)

## Configuration options

Need more than the happy path from Path A? Configure only what you need:

- **Resource loading**
  - **Default:** autodetected from Spring Data repositories when possible.
  - **Override when needed:** register a custom `ResourceResolver<T>` for special loading rules.

- **Resource owner detection**
  - **Default:** reflection-based detection via `@Owner` (with sensible naming fallbacks).
  - **Override when needed:** provide a custom `OwnerResolver`.

- **Principal-to-owner mapping**
  - **Default:** if your principal implements `OwnablePrincipal`, mapping is automatic.
  - **Override when needed:** provide a `PrincipalOwnershipResolver<T>` for your principal type.

- **Identifier types**
  - Owner IDs are handled as `String`.
  - Resource IDs remain whatever your application uses (`UUID`, `Long`, `String`, etc.).

If you are just getting started, go back to [Path A](#path-a-add-ownable-to-an-existing-spring-boot-app).

## Architecture

```
Request
  ↓
Spring Security (Authentication)
  ↓
@Permit Detected
  ↓
Ownable Pipeline
  ├─ ResourceLoadStep (load object)
  ├─ OwnerResolutionStep (extract owner ID)
  └─ OwnershipVerificationStep (user owns it + action allowed?)
  ↓
Allow → Continue / Deny → 403
```

### Decisions and observability

Every check resolves to an `AuthorizationDecision` (allow **or** deny) - denial is
a recorded result, not an exception. The Spring layer maps a denied decision to
Spring Security's `AccessDeniedException` (HTTP 403); `AccessDeniedException`
remains the single HTTP boundary.

To observe outcomes (audit logging, metrics, caching) without modifying the
pipeline, register an `AuthorizationListener`. Its `onDecision` callback fires for
every resolved decision:

```java
engine.addListener((context, decision) -> {
    log.info("{} on {} -> {} ({})",
        context.getAction(), context.getResourceType().getSimpleName(),
        decision.isAllowed() ? "ALLOW" : "DENY", decision.reason());
});
```

### Failure model and error codes

Ownable throws typed runtime failures that all extend `OwnableFailureException`.
Each one carries a stable code from `ErrorCodes`.

- `OwnableFailedToValidateException` - invalid caller-provided values
- `OwnableFailedToConfigureException` - missing/invalid framework setup
- `OwnableInvalidPipelineStateException` - invalid internal pipeline state

Access-denied outcomes remain decision-driven and are mapped at the Spring HTTP
boundary to `AccessDeniedException` (403).

## Example Application

See `ownable-example` for two runnable variants:
- Default mode: pure autodetection (`@Id` + Spring Data repositories)
- `custom` profile: explicit `ResourceResolver` and custom `OwnerResolver`

Detailed steps: `ownable-example/README.md`

Quick start:

```bash
mvn -pl ownable-example spring-boot:run

# Custom mode
mvn -pl ownable-example spring-boot:run -Dspring-boot.run.profiles=custom

# Test authorization
curl -u alice:alice123 http://localhost:8080/api/posts/[alice-post-id]
# → 200 OK (Alice's own post)

curl -u alice:alice123 http://localhost:8080/api/posts/[bob-post-id]
# → 403 Forbidden (Bob's post)
```

If you want to verify both modes from the command line:

```bash
mvn -pl ownable-example -am test
```

## Key Design

- Zero XML, 100% Java
- Auto-configuration enabled
- Annotation-driven
- Type-safe with no magic
- Minimal reflection
- Pipeline architecture for extensibility

## Documentation

- [Example App](ownable-example/README.md) - Full working example with tests
- [CRUD Before/After Walkthrough](docs/example.md) - Real-world migration example and required setup checklist
- [Exception Codes](docs/exception-codes.md) - `ErrorCodes` catalog with causes and remediation guidance

## Coming Soon

- ACL-style ownership handling for owner / group / everyone
- Built-in audit logging module (extension hook already available via `AuthorizationListener`)
- Role-based rules
- Sharing and delegation

