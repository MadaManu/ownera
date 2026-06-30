# Ownable Example Modes

This module shows two ways to use Ownable.

## 1) Default mode: autodetection only

This is the simplest setup and the best starting point for most apps.

Ownable will automatically:
- discover Spring Data repositories
- infer the resource `@Id`
- resolve the current principal through the default `OwnablePrincipal` or a registered resolver
- detect the resource owner via reflection (`@Owner` or common naming patterns)

Run it:

```bash
mvn -pl ownable-example spring-boot:run
```

Try it:

```bash
curl -u alice:alice123 http://localhost:8080/api/posts/<post-id>
curl -u bob:bob123 http://localhost:8080/api/posts/<post-id>
```

## 2) Custom mode: override Ownable defaults

Enable the `custom` profile to see how to replace the defaults with explicit beans:
- `BlogPostResolver` for explicit resource loading
- `CustomOwnableConfiguration#customOwnerResolver()` for custom owner-field strategy

Run it:

```bash
mvn -pl ownable-example spring-boot:run -Dspring-boot.run.profiles=custom
```

Use this mode when you want to see how Ownable behaves with application-specific configuration.

## Test suite

This module contains integration tests for both modes:
- `BlogPostControllerIntegrationTest` → default autodetection mode
- `BlogPostControllerCustomProfileIntegrationTest` → custom profile mode

Run just the example tests:

```bash
mvn -pl ownable-example -am test
```

